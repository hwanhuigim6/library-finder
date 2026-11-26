# 한 번에 몇 권? — 배포용 이미지 (Maven으로 빌드 → Tomcat 11 + JDK 25에서 실행)
#
#   docker build -t library-finder .
#   실행할 때 넣을 환경변수: D4L_AUTH_KEY, DB_URL, DB_USER, DB_PASSWORD
#                       (선택) D4L_DAILY_CAP(기본 500), PORT(기본 8080), D4L_BASE_URL
#   비밀값은 이 파일·이미지에 넣지 않는다. 호스팅 서비스의 환경변수 설정으로만 넣는다.

# ---- 1) 빌드: 단위 테스트까지 돌리고 WAR를 만든다 ----
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
# RegionSeedTest가 sql/02_region_seed.sql을 읽는다
COPY sql ./sql
RUN mvn -B -ntp package

# ---- 2) 실행 ----
FROM tomcat:11.0-jdk25-temurin
# 힙을 256MB로 고정한다 (호스팅은 쓴 메모리만큼 요금·크레딧이 줄어든다. 이 앱은 256MB면 충분)
ENV TZ=Asia/Seoul \
    CATALINA_OPTS="-Xms64m -Xmx256m -XX:+UseSerialGC -Dfile.encoding=UTF-8"

# - 기본 예제 앱을 지우고 이 앱을 ROOT로 둔다 → https://주소/ 가 바로 첫 화면
# - RemoteIpValve: 호스팅 서비스의 프록시가 https를 처리하므로, X-Forwarded-Proto/For를 믿어
#   request.isSecure()·방문자 IP를 바르게 본다 (쿠키 Secure, 상대 redirect 유지)
# - ErrorReportValve: Tomcat 오류 화면에 서버 버전·내부 오류를 내지 않는다
RUN rm -rf /usr/local/tomcat/webapps/* /usr/local/tomcat/webapps.dist \
 && sed -i 's#</Host>#  <Valve className="org.apache.catalina.valves.RemoteIpValve" remoteIpHeader="x-forwarded-for" protocolHeader="x-forwarded-proto" />\n        <Valve className="org.apache.catalina.valves.ErrorReportValve" showReport="false" showServerInfo="false" />\n      </Host>#' /usr/local/tomcat/conf/server.xml \
 && grep -q RemoteIpValve /usr/local/tomcat/conf/server.xml

COPY --from=build /app/target/library-finder.war /usr/local/tomcat/webapps/ROOT.war
COPY docker/start.sh /usr/local/bin/start.sh

EXPOSE 8080
CMD ["sh", "/usr/local/bin/start.sh"]

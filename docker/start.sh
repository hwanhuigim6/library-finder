#!/bin/sh
# 호스팅 서비스가 정해 주는 포트(환경변수 PORT)로 Tomcat을 연다. 없거나 숫자가 아니면 8080.
PORT="${PORT:-8080}"
case "$PORT" in
  ''|*[!0-9]*) PORT=8080 ;;
esac
sed -i "s/port=\"8080\" protocol=\"HTTP\/1.1\"/port=\"${PORT}\" protocol=\"HTTP\/1.1\"/" /usr/local/tomcat/conf/server.xml
echo "Tomcat HTTP 포트: ${PORT}"
exec catalina.sh run

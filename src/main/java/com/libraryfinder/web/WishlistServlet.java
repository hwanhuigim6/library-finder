package com.libraryfinder.web;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.libraryfinder.config.MissingConfigException;
import com.libraryfinder.dao.RegionDao;
import com.libraryfinder.dao.WishDao;
import com.libraryfinder.dao.WishItem;
import com.libraryfinder.service.RegionCatalog;
import com.libraryfinder.service.Selection;
import com.libraryfinder.util.Validators;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * 화면 2 — 관심 도서와 비교 설정 (PLAN.md 6장 R3). GET /wishlist?sort=&region=&dtl=&sel=1&isbn=…
 *
 * DB만 읽는다 (wish_item ⋈ book, region). 주소창의 region·dtl·isbn은 "미리 선택"에만 쓰고,
 * region 표와 관심 목록으로 검증한 값만 화면에 반영한다. 실제 거부는 POST /collect가 한 번 더 한다.
 *
 * sel=1이면 isbn 값들이 체크 상태 그대로다 (빼기·검증 실패 후 돌아올 때). 없으면 기본값:
 * 10권 이하면 모두 체크, 넘으면 모두 해제.
 */
@WebServlet("/wishlist")
public class WishlistServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private WishDao wishDao;
    private RegionDao regionDao;

    @Override
    public void init() {
        this.wishDao = new WishDao();
        this.regionDao = new RegionDao();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("flash", Flash.take(req));
        WishItem.Sort sort = WishItem.Sort.from(req.getParameter("sort"));
        String region = Validators.trimToEmpty(req.getParameter("region"));
        String dtl = Validators.trimToEmpty(req.getParameter("dtl"));
        boolean explicit = "1".equals(req.getParameter("sel"));

        List<WishItem> items = List.of();
        RegionCatalog regions = RegionCatalog.of(List.of());
        try {
            items = wishDao.list(Visitor.id(req, resp), sort);
            regions = regionDao.load();
        } catch (SQLException | MissingConfigException e) {
            req.setAttribute("dbError", Errors.db("관심 목록을 읽지", e));
        }

        // 주소창 지역값: region 표에 있는 조합만 미리 선택한다
        List<String> warnings = new ArrayList<>();
        if (regions.isEmpty()) {
            region = "";
            dtl = "";
        } else {
            if (!region.isEmpty() && !regions.isProvince(region)) {
                warnings.add("주소의 광역 지역코드가 올바르지 않아 지역을 선택하지 않았습니다.");
                region = "";
                dtl = "";
            }
            if (!dtl.isEmpty() && !regions.isDistrictOf(region, dtl)) {
                warnings.add(region.isEmpty()
                        ? "광역 지역 없이 세부지역만 올 수 없어 세부지역을 선택하지 않았습니다."
                        : "주소의 세부지역이 " + regions.provinceName(region) + "에 속하지 않아 세부지역을 선택하지 않았습니다.");
                dtl = "";
            }
        }

        // 체크 상태
        Set<String> checked = new LinkedHashSet<>();
        if (explicit) {
            Set<String> picked = cleanIsbns(req.getParameterValues("isbn"), null);
            items.stream().map(i -> i.book().isbn13()).filter(picked::contains).forEach(checked::add);
        } else if (items.size() <= Selection.MAX_BOOKS) {
            items.forEach(i -> checked.add(i.book().isbn13()));
        }

        List<WishRow> rows = items.stream()
                .map(i -> new WishRow(i, checked.contains(i.book().isbn13()),
                        Validators.safeHttpUrl(i.book().imageUrl())))
                .toList();

        Map<String, String> sortUrls = new LinkedHashMap<>();
        for (WishItem.Sort s : WishItem.Sort.values()) {
            sortUrls.put(s.getParam(), url(req.getContextPath(), s, region, dtl, checked));
        }

        req.setAttribute("rows", rows);
        req.setAttribute("regions", regions);
        req.setAttribute("region", region);
        req.setAttribute("dtl", dtl);
        req.setAttribute("sort", sort);
        req.setAttribute("sorts", WishItem.Sort.values());
        req.setAttribute("sortUrls", sortUrls);
        req.setAttribute("checkedCount", checked.size());
        req.setAttribute("maxBooks", Selection.MAX_BOOKS);
        req.setAttribute("warnings", warnings);
        req.getRequestDispatcher("/WEB-INF/views/wishlist.jsp").forward(req, resp);
    }

    /**
     * POST(빼기·도서관 찾기) 뒤 돌아갈 주소. 폼이 보낸 정렬·지역·체크 상태를 이어 가되,
     * 형식이 맞는 값만 다시 조립한다 (주소에 다른 글자가 섞이거나 다른 사이트로 튀지 않는다).
     *
     * @param drop 체크 목록에서 뺄 ISBN (빼기 한 책). 없으면 null
     */
    static String backUrl(HttpServletRequest req, String drop) {
        String region = Validators.trimToEmpty(req.getParameter("region"));
        String dtl = Validators.trimToEmpty(req.getParameter("dtl"));
        return url(req.getContextPath(),
                WishItem.Sort.from(req.getParameter("sort")),
                region.matches("\\d{2}") ? region : "",
                dtl.matches("\\d{5}") ? dtl : "",
                cleanIsbns(req.getParameterValues("isbn"), drop));
    }

    /** /wishlist?sort=…&region=…&dtl=…&sel=1&isbn=…  (값은 모두 URL 인코딩, 기본 정렬은 생략) */
    static String url(String contextPath, WishItem.Sort sort, String region, String dtl, Collection<String> isbns) {
        StringBuilder sb = new StringBuilder(contextPath).append("/wishlist?sel=1");
        if (sort != WishItem.Sort.ADDED) {
            sb.append("&sort=").append(enc(sort.getParam()));
        }
        if (!region.isEmpty()) {
            sb.append("&region=").append(enc(region));
        }
        if (!dtl.isEmpty()) {
            sb.append("&dtl=").append(enc(dtl));
        }
        for (String isbn : isbns) {
            sb.append("&isbn=").append(enc(isbn));
        }
        return sb.toString();
    }

    /** 올바른 ISBN13만, 순서 유지·중복 제거. 화면에서 올 수 없을 만큼 많으면 버린다. */
    private static Set<String> cleanIsbns(String[] raw, String drop) {
        Set<String> out = new LinkedHashSet<>();
        if (raw == null || raw.length > Selection.MAX_RAW_VALUES) {
            return out;
        }
        for (String r : raw) {
            String isbn = Validators.normalizeIsbn(r);
            if (Validators.isValidIsbn13(isbn) && !isbn.equals(drop)) {
                out.add(isbn);
            }
        }
        return out;
    }

    private static String enc(String s) {
        return URLEncoder.encode(s, StandardCharsets.UTF_8);
    }
}

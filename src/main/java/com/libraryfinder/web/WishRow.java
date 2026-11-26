package com.libraryfinder.web;

import com.libraryfinder.dao.WishItem;

/**
 * 관심 목록 화면의 한 줄.
 *
 * @param checked  비교 대상으로 체크되어 있는지
 * @param coverUrl http(s) 주소일 때만 값이 있다 (Validators.safeHttpUrl)
 */
public record WishRow(WishItem item, boolean checked, String coverUrl) {
}

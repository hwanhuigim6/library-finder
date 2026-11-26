package com.libraryfinder.dao;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** 집계 SQL 문장 (DB 없이). 실제 숫자 비교는 VERIFY.md 4단계에서 MySQL로 직접 돌린다. */
class CompareDaoTest {

    @Test
    void 선택_권수만큼_자리표시자() {
        assertEquals("?", CompareDao.placeholders(1));
        assertEquals("?, ?, ?", CompareDao.placeholders(3));
        assertThrows(IllegalArgumentException.class, () -> CompareDao.placeholders(0));
    }

    @Test
    void 집계_SQL은_성공한_수집만_세고_HAVING으로_거른다() {
        String sql = CompareDao.aggregateSql(4);
        assertTrue(sql.contains("f.isbn13 IN (?, ?, ?, ?)"), sql);
        assertTrue(sql.contains("f.succeeded_at IS NOT NULL"), sql);
        assertTrue(sql.contains("COUNT(DISTINCT f.isbn13) AS held_count"), sql);
        assertTrue(sql.contains("HAVING COUNT(DISTINCT f.isbn13) >= ?"), sql);
        assertTrue(sql.contains("ORDER BY held_count DESC, l.lib_name ASC"), sql);
        assertEquals(4 + 3, sql.chars().filter(ch -> ch == '?').count());   // ISBN 4 + region, dtl, min
    }
}

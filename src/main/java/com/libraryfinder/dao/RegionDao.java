package com.libraryfinder.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.libraryfinder.service.RegionCatalog;

/** region 테이블 (읽기 전용 seed: sql/02_region_seed.sql). */
public class RegionDao {

    /** 비어 있으면(seed를 아직 실행하지 않음) 빈 RegionCatalog. */
    public RegionCatalog load() throws SQLException {
        List<RegionCatalog.Region> rows = new ArrayList<>();
        try (Connection c = Db.open();
             PreparedStatement ps = c.prepareStatement("SELECT code, name, parent_code FROM region ORDER BY code");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                rows.add(new RegionCatalog.Region(rs.getString(1), rs.getString(2), rs.getString(3)));
            }
        }
        return RegionCatalog.of(rows);
    }
}

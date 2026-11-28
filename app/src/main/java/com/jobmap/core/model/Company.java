package com.jobmap.core.model;

import java.io.Serializable;

/** Hồ sơ / thông tin công ty của nhà tuyển dụng. */
public class Company implements Serializable {
    private static final long serialVersionUID = 1L;

    public long id;
    public String ownerId = "";      // uid của nhà tuyển dụng (Firebase uid hoặc id do module đăng nhập cấp)
    public String name = "";         // tên đăng ký kinh doanh
    public String shortName = "";    // tên thương hiệu hiển thị
    public String taxCode = "";
    public String industry = "";
    public String size = "";
    public int foundedYear;
    public String website = "";
    public String address = "";
    public double latitude;
    public double longitude;
    public String description = "";
    public String benefits = "";     // mỗi phúc lợi một dòng
    public String logoUri = "";
    public String coverUri = "";
    public boolean verified;

    public String getDisplayName() {
        if (shortName != null && !shortName.trim().isEmpty()) return shortName;
        if (name != null && !name.trim().isEmpty()) return name;
        return "Chưa đặt tên công ty";
    }
}

package com.jobmap.job.model;

import java.util.ArrayList;
import java.util.List;

/** Kết quả phân trang của server: { totalItems, page, size, items: [...] }. */
public class PageResponse<T> {
    private int totalItems;
    private int page;
    private int size;
    private List<T> items = new ArrayList<>();

    public PageResponse() { }

    public PageResponse(int totalItems, int page, int size, List<T> items) {
        this.totalItems = totalItems;
        this.page = page;
        this.size = size;
        this.items = items;
    }

    public int getTotalItems() { return totalItems; }
    public int getPage() { return page; }
    public int getSize() { return size; }
    public List<T> getItems() { return items; }

    /** Còn trang kế tiếp hay không (dùng cho phân trang khi cuộn). */
    public boolean hasMore() { return (page + 1) * size < totalItems; }
}

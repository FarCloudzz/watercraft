package com.watercraft.common.query;

/**
 * 分页入参。页码从 1 开始，页码/页大小越界时自动归一化。
 *
 * <p>用 GET 时由 query 参数绑定，用 POST 时由 body 字段绑定 —— 两种方式都靠标准的
 * JavaBean setter 工作，所以这里不写成 record。
 */
public class PageQuery {

    private static final int DEFAULT_PAGE_NUM = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 200;

    private Integer pageNum;
    private Integer pageSize;

    public int getPageNum() {
        return (pageNum == null || pageNum < 1) ? DEFAULT_PAGE_NUM : pageNum;
    }

    public void setPageNum(Integer pageNum) {
        this.pageNum = pageNum;
    }

    public int getPageSize() {
        if (pageSize == null || pageSize < 1) {
            return DEFAULT_PAGE_SIZE;
        }
        return Math.min(pageSize, MAX_PAGE_SIZE);
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize;
    }

    /** 供 SQL 使用的偏移量 */
    public long offset() {
        return (long) (getPageNum() - 1) * getPageSize();
    }
}

package com.fast.system.model.common;

import lombok.Data;

import java.util.List;

/**
 * 表格数据信息，用于前端展示表格数据。
 */

@Data
public class TableDataInfo<T> {
    private int code;
    private String msg;
    private List<T> rows;
    private Long total;

}

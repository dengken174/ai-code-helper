// com/yupi/aicodehelper/common/PageResult.java
package com.yupi.aicodehelper.common;

import lombok.Data;
import java.util.List;

/**
 * 分页结果通用类（完全适配 MyBatis-Plus IPage）
 */
@Data // 必须加@Data，自动生成getter/setter/toString等
public class PageResult<T> {
    // 当前页数据列表
    private List<T> records;

    // 总记录数（MyBatis-Plus IPage返回Long类型）
    private Long total;

    // 每页条数（MyBatis-Plus IPage返回Integer类型）
    private Integer size;

    // 当前页码（MyBatis-Plus IPage返回Long类型）
    private Long current;

    // 总页数（MyBatis-Plus IPage返回Long类型）
    private Long pages;

    public PageResult(long total, List<T> records) {
    }

    public PageResult() {

    }
}
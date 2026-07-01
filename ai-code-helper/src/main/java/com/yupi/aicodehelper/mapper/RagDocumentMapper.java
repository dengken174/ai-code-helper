package com.yupi.aicodehelper.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yupi.aicodehelper.dto.RagDocumentQuery;
import com.yupi.aicodehelper.entity.RagDocument;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

// RagDocumentMapper.java
@Mapper
public interface RagDocumentMapper extends BaseMapper<RagDocument> {
    // 分页查询文档列表
    IPage<RagDocument> selectDocPage(IPage<RagDocument> page, @Param("query") RagDocumentQuery query);
    
    // 根据文件名查询（避免重复）
    RagDocument selectByFileName(@Param("fileName") String fileName);
}
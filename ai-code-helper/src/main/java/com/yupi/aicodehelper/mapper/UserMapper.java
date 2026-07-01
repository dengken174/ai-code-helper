package com.yupi.aicodehelper.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yupi.aicodehelper.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 用户Mapper接口
 */
@Mapper
public interface UserMapper extends BaseMapper<User> {
    /**
     * 根据用户名查询用户
     * 使用参数绑定防止SQL注入
     */
    @Select("select * from t_user u where u.username = #{username}")
    User selectByUsername(@Param("username") String username);

    @Select("SELECT COUNT(*) FROM t_user WHERE create_time BETWEEN #{startTime} AND #{endTime}")
    long countByCreateTimeBetween(@Param("startTime") java.time.LocalDateTime startTime, @Param("endTime") java.time.LocalDateTime endTime);
}
package com.fyf.mapper;

import com.fyf.entity.User;
import com.fyf.entity.UserBlacklist;
import com.fyf.vo.BlackListVO;
import com.fyf.vo.UserVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.Set;
import java.util.List;

@Mapper
public interface UserMapper {
    @Select("select * from user where username=#{username}")
    User selectByUsername(String username);

    @Select("select * from user where phone=#{phone}")
    User selectByPhone(String phone);

    @Select("select * from user where id=#{id}")
    User selectById(Long id);

    void insert(User user);

    @Select("select user_black from user_blacklist where user_id=#{userId} and status=1")
    Set<Long> queryBlackAuthorByUserId(Long userId);

    @Select("select exists(select 1 from user_blacklist where user_id=#{userId} and user_black=#{blackId} and status=1)")
    Boolean isBlack(Long userId,Long blackId);

    @Select("select username,nickname,avatar,status,create_time as createTime from user where id=#{userId}")
    UserVO getUser(Long userId);

    List<BlackListVO> getBlackList(Long userId,Integer status,Integer pageSize, String cursorValue, Long cursorValueId);

    Integer insertblack(UserBlacklist userBlacklist);

    @Select("select user_id as userId,user_black as userBlack,status from user_blacklist where id=#{id}")
    UserBlacklist getBlackById(Long id);
}

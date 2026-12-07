package com.fyf.mapper;

import com.fyf.dto.LetterDTO;
import com.fyf.entity.Letter;
import org.apache.ibatis.annotations.MapKey;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Mapper
public interface BottleMapper {

    Integer updateLetter(Letter letter,Integer oldStatus);

    Integer insertLetter(Letter letter);

    @Select("select id,user_id as userId,before_id as beforeId,related_id as relatedId,article,reply_or_not as replyOrNot,status,create_time as createTime from letter where id=#{id}")
    Letter getLetterById(Long id);

    List<LetterDTO> getReplysByUserId(Long userId, Long status, Set<Long> black,Integer pageSize,String cursorValue,Long cursorId);

    List<LetterDTO> myReplys(Long userId,Set<Long> black,Integer pageSize, String cursorValue,Long cursorId);

    @Select("select exists(select 1 from user_blacklist where user_id=#{userId} and user_black=#{userBlack})")
    Boolean checkBlackOrNot(Long userId,Long userBlack);

    List<LetterDTO> getAllLettersById(Long userId,Set<Long> black,Integer pageSize, String cursorValue,Long cursorId);

    @MapKey("id")
    Map<Long, Map<String,Object>> getTextsByIds(@Param("beforeIdList") List<Long> beforeIdList);

    // 查询：待捞取，创建时间超过7天的瓶子id，分页limit
    List<Long> selectExpiredLetterBatch(@Param("status") Integer status, @Param("pageSize") Integer pageSize);

    // 条件更新，单独写这个也可以，复用你原来的updateLetter也行
    int setLetterExpiredById(@Param("id") Long id,@Param("newStatus") Integer newStatus, @Param("oldStatus") Integer oldStatus);

}

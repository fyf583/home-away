package com.fyf.mapper;

import com.fyf.dto.CommentDTO;
import com.fyf.entity.Comment;
import com.fyf.vo.CommentVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.*;

@Mapper
public interface CommentMapper {
    Integer insertComment(Comment comment);

    @Update("update comment set status=2 where id=#{id}")
    void deleteComment(Long id);

    List<CommentVO> selectAllCommentByPostId(Long postId,Set<Long> blackUserIdSet,String cursorValue,Integer cursorId,Integer pageSize);

}

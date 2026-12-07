package com.fyf.mapper;

import com.fyf.dto.*;
import com.fyf.entity.*;
import org.apache.ibatis.annotations.*;

import java.util.List;
import java.util.Set;

@Mapper
public interface PostMapper {
    List<PostConciseDTO> getPosts(
            @Param("categoryId") Integer categoryId,
            @Param("sortColumn") String sortColumn,
            @Param("compareSymbolMain") String compareSymbolMain,
            @Param("compareSymbolAux") String compareSymbolAux,
            @Param("orderSql") String orderSql,
            @Param("cursorValue") PostCursor cursorValue,
            @Param("pageSize") Integer pageSize,
            @Param("blackAuthorIdSet") Set<Long> blackAuthorIdSet,
            @Param("status") Integer status
    );

    Integer insertPost(Post post);

    @Select("select id,user_id as userId,user_name as userName,title,content,status,category_id as categoryId,like_count as likeCount,version,create_time as createTime from post where id=#{postId}")
    Post getPostById(Long postId);

    Integer updatePost(Post post);

    List<PostConciseDTO> getDrafts(Long userId,Integer status,String cursorTime,Long cursorId,Integer limit);

    void setLikeCount(@Param("postId") Long postId, @Param("delta") Integer delta);

    void batchInsertLike(@Param("list") List<LikeEvent> list);

    void batchDeleteLike(@Param("list") List<LikeEvent> list);

    List<PostConciseDTO> getUserPosts(Long userId,String cursorValue,Integer pageSize);

    List<PostConciseDTO> getLikes(Long userId, String cursorValue,Long cursorId, Integer pageSize);

    List<PostConciseDTO> getIsLikeAndLikeCount(@Param("posts") List<PostConciseDTO> posts,Long userId);

    List<PostConciseDTO> getLikeCount(List<PostConciseDTO> posts);

    PostDTO getIsLikeAndLikeCountPost(Long userId, Long postId);

    PostDTO getLikeCountPost(Long postId);

    Boolean isBlacked(@Param("userId") Long userId, @Param("targetUser") Long targetUser);

    void insertLike(LikePost like);

    List<PostDTO> countLikesByPost();

    void setLikeCountDirectly(Long postId, Long count);

    List<PostConciseDTO> getOtherIsLikeAndLikeCount(List<PostConciseDTO> likes, Long userId);

    LikePost selectByUserPost(Long userId,Long postId);
}

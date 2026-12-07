package com.fyf.service;

import com.fyf.dto.*;
import com.fyf.vo.CommentVO;
import com.fyf.vo.CursorPageVO;

import java.util.List;
import java.util.Map;

public interface PostService {
    CursorPageVO<PostConciseDTO> getPostsList(PostSelectDTO selectDTO);

    void sendPost(PostDTO post);

    void sendComment(CommentDTO comment);

    void black(UserBlackDTO userBlacklistDTO);

    void cancelBlack(UserBlackDTO userBlacklistDTO);

    void likePost(LikeDTO likeDTO);

    PostDTO getPostDetail(Long postId);

    void editPost(PostEditDTO postEditDTO);

    Boolean isAuthor(Long authorId);

    void deletePost(Long postId);

    void draft(PostDTO postDTO);

    CursorPageVO<PostConciseDTO> getDraftsList(DraftPageDTO draftPageDTO);

    void submitPost(Long postId);

    CursorPageVO<CommentVO> getComments(CommentPageDTO commentPageDTO);

    CursorPageVO<PostConciseDTO> likes(PostPageDTO postPageDTO);

    void setDraft(Long postId);

    CursorPageVO<Map<String, Object>> searchPost(String keyword, int pageSize, Object cursorValue, Long cursorId);
}

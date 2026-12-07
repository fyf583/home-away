package com.fyf.service.es;

import cn.hutool.json.JSONConfig;
import cn.hutool.json.JSONUtil;
import com.fyf.vo.CursorPageVO;
import org.elasticsearch.action.delete.DeleteRequest;
import org.elasticsearch.action.delete.DeleteResponse;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.action.update.UpdateRequest;
import org.elasticsearch.action.update.UpdateResponse;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.client.indices.CreateIndexRequest;
import org.elasticsearch.client.indices.GetIndexRequest;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.index.query.BoolQueryBuilder;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.elasticsearch.search.sort.SortBuilders;
import org.elasticsearch.search.sort.SortOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class EsPostService {

    @Autowired
    private RestHighLevelClient restHighLevelClient;

    private static final String POST_INDEX = "post_index";

    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    // 创建帖子索引
    public boolean createPostIndex() throws IOException {
        GetIndexRequest getIndexRequest = new GetIndexRequest(POST_INDEX);
        boolean exists = restHighLevelClient.indices().exists(getIndexRequest, org.elasticsearch.client.RequestOptions.DEFAULT);
        if (exists) {
            System.out.println("post_index索引已存在");
            return false;
        }
        CreateIndexRequest createIndexRequest = new CreateIndexRequest(POST_INDEX);
        restHighLevelClient.indices().create(createIndexRequest, org.elasticsearch.client.RequestOptions.DEFAULT);
        return true;
    }

    // 新增 / 全量覆盖更新文档
    public void savePostDoc(Map<String,Object> postDoc, Long postId) throws IOException {
        IndexRequest indexRequest = new IndexRequest(POST_INDEX);
        indexRequest.id(postId.toString());
        String jsonStr = JSONUtil.toJsonStr(postDoc, JSONConfig.create().setIgnoreNullValue(true));
        indexRequest.source(jsonStr, XContentType.JSON);
        IndexResponse response = restHighLevelClient.index(indexRequest, org.elasticsearch.client.RequestOptions.DEFAULT);
        System.out.println("ES保存帖子结果：" + response.status());
    }

    // 局部更新文档（只更新传入字段）
    public void updatePostDoc(Long postId, Map<String,Object> updateFields) throws IOException {
        UpdateRequest updateRequest = new UpdateRequest(POST_INDEX, postId.toString());
        updateRequest.doc(updateFields);
        UpdateResponse response = restHighLevelClient.update(updateRequest, org.elasticsearch.client.RequestOptions.DEFAULT);
        System.out.println("ES局部更新结果："+response.status());
    }

    // 删除帖子文档
    public void deletePostDoc(Long postId) throws IOException {
        DeleteRequest deleteRequest = new DeleteRequest(POST_INDEX, postId.toString());
        DeleteResponse response = restHighLevelClient.delete(deleteRequest, org.elasticsearch.client.RequestOptions.DEFAULT);
        System.out.println("ES删除帖子，状态："+response.status());
    }

    public CursorPageVO<Map<String,Object>> searchPostByCursor(String keyword, int pageSize, Object cursorValue, Long cursorId) throws IOException {
        SearchRequest searchRequest = new SearchRequest(POST_INDEX);
        SearchSourceBuilder sourceBuilder = new SearchSourceBuilder();

        BoolQueryBuilder boolQuery = QueryBuilders.boolQuery();
        if(keyword != null && !keyword.trim().isEmpty()){
            boolQuery.should(QueryBuilders.matchPhraseQuery("title", keyword));
            boolQuery.should(QueryBuilders.matchPhraseQuery("content", keyword));
            boolQuery.minimumShouldMatch(1);
        }
        sourceBuilder.query(boolQuery);
        sourceBuilder.size(pageSize);

        sourceBuilder.sort(SortBuilders.fieldSort("createTime").order(SortOrder.DESC));
        sourceBuilder.sort(SortBuilders.fieldSort("id").order(SortOrder.DESC));

        if(cursorValue != null && cursorId != null){
            sourceBuilder.searchAfter(new Object[]{cursorValue, cursorId});
        }

        searchRequest.source(sourceBuilder);
        SearchResponse response = restHighLevelClient.search(searchRequest, org.elasticsearch.client.RequestOptions.DEFAULT);

        List<Map<String,Object>> records = new ArrayList<>();
        Object lastCursorValue = null;
        Long lastCursorId = null;

        for (SearchHit hit : response.getHits().getHits()) {
            Map<String, Object> sourceMap = hit.getSourceAsMap();
            Object createTimeObj = sourceMap.get("createTime");
            lastCursorValue = createTimeObj;

            if(createTimeObj instanceof Long) {
                long ts = (Long) createTimeObj;
                LocalDateTime localDateTime = Instant.ofEpochMilli(ts)
                        .atZone(ZoneId.of("Asia/Shanghai"))
                        .toLocalDateTime();
                String dateStr = localDateTime.format(FORMATTER);
                sourceMap.put("createTime", dateStr);
            }

            Object idObj = sourceMap.get("id");
            lastCursorId = Long.parseLong(idObj.toString());
            records.add(sourceMap);
        }

        CursorPageVO<Map<String,Object>> pageVO = new CursorPageVO<>();
        pageVO.setList(records);
        pageVO.setHasMore(records.size() == pageSize);
        pageVO.setNextCursor(lastCursorValue);
        pageVO.setNextCursorId(lastCursorId);

        return pageVO;
    }

}

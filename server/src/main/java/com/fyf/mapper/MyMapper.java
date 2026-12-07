package com.fyf.mapper;

import com.fyf.dto.CountDTO;
import com.fyf.dto.PostConciseDTO;
import com.fyf.dto.PostDTO;
import com.fyf.dto.PostPageDTO;
import com.fyf.vo.UserVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface MyMapper {

    CountDTO getCount(Long userId);

}

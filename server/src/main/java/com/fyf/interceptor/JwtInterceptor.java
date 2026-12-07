package com.fyf.interceptor;

import com.fyf.utils.BaseContext;
import com.fyf.utils.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class JwtInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String token = request.getHeader("token");
        if(token == null || token.isEmpty()){
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("token is empty");
            return false;
        }

        // 校验token有效性
        if(!JwtUtil.verifyToken(token)){
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.getWriter().write("token invalid or expired");
            return false;
        }
        Long userId = JwtUtil.getUserIdByToken(token);
        request.setAttribute("userId", userId);
        // 关键新增：写入ThreadLocal，供Service层BaseContext读取
        BaseContext.setCurrentId(userId);
        return true;
    }

    // 新增回调方法：请求完成后清理线程数据
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex){
        BaseContext.remove();
    }
}

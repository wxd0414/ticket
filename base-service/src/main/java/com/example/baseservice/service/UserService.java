package com.example.baseservice.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.baseservice.entity.User;
import com.example.baseservice.mapper.UserMapper;
import com.example.baseservice.util.DesensitizationUtil;
import com.example.baseservice.util.JwtUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Service
public class UserService {
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public UserService(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    /**
     * 用户注册
     */
    public User register(String username, String password, String nickname) {
        // 检查用户名是否已存在
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        if (userMapper.selectCount(wrapper) > 0) {
            log.warn("用户注册失败: 用户名已存在 - {}", DesensitizationUtil.desensitizeUsername(username));
            throw new RuntimeException("用户名已存在");
        }
        
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setNickname(nickname != null ? nickname : username);
        user.setCreateTime(LocalDateTime.now());
        user.setUpdateTime(LocalDateTime.now());
        user.setDeleted(0);
        
        userMapper.insert(user);
        log.info("用户注册成功: username={}, nickname={}", 
                DesensitizationUtil.desensitizeUsername(username),
                DesensitizationUtil.desensitizeName(user.getNickname()));
        return user;
    }

    /**
     * 用户登录，返回 token 和用户信息
     */
    public Map<String, Object> login(String username, String password) {
        // 查询用户
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(User::getUsername, username);
        User user = userMapper.selectOne(wrapper);
        
        if (user == null) {
            log.warn("用户登录失败: 用户名不存在 - {}", DesensitizationUtil.desensitizeUsername(username));
            throw new RuntimeException("用户名或密码错误");
        }

        // 验证密码
        if (!passwordEncoder.matches(password, user.getPassword())) {
            log.warn("用户登录失败: 密码错误 - username={}", DesensitizationUtil.desensitizeUsername(username));
            throw new RuntimeException("用户名或密码错误");
        }

        // 生成Token
        String token = jwtUtil.generateToken(user.getId(), user.getUsername());

        log.info("用户登录成功: username={}, nickname={}, userId={}", 
                DesensitizationUtil.desensitizeUsername(username),
                DesensitizationUtil.desensitizeName(user.getNickname()),
                user.getId());

        // 返回结果 - 将 User 对象放入 Map,Jackson 会自动脱敏
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("userId", user.getId());
        result.put("user", user);  // 直接放 User 对象,触发注解脱敏
        return result;
    }

    /**
     * 根据 ID 获取用户
     */
    public User getById(Long id) {
        return userMapper.selectById(id);
    }
}

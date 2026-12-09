package org.example.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.DTO.UserPageQuery;
import org.example.Repository.SysUserRepository;
import org.example.VO.FileVO;
import org.example.VO.UserVO;
import org.example.entity.UploadFile;
import org.example.entity.User;
import org.example.exception.BusinessException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@RequiredArgsConstructor
@Service
public class SysUserService {
    final SysUserRepository sysUserRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    private UserVO toVO(User e) {
        if  (e == null) {
            return null;
        }
        return UserVO.builder()
                .userNo(e.getUserNo())
                .username(e.getUsername())
                .nickname(e.getNickname())
                .email(e.getEmail())
                .phone(e.getPhone())
                .status(e.getStatus())
                .createTime(e.getCreateTime())
                .build();
    }

    public User getUserByUsername(String username) {
        return sysUserRepository.findByusername(username);
    }


    public Page<UserVO> getUserList(UserPageQuery q) {
        Pageable pageable = q.toPageable();          // ← 一行搞定校验 + 分页

        Specification<User> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(q.getUsername())) {
                predicates.add(cb.like(root.get("username"),
                        "%" + q.getUsername().trim() + "%"));
            }
            if (StringUtils.hasText(q.getEmail())) {
                predicates.add(cb.like(root.get("email"),
                        "%" + q.getEmail().trim() + "%"));
            }

            if (StringUtils.hasText(q.getStatus())) {
                predicates.add(cb.equal(root.get("status"), q.getStatus()));
            }
            // 以后加筛选：照上面格式加 if 块即可

            return predicates.isEmpty()
                    ? cb.conjunction()
                    : cb.and(predicates.toArray(new Predicate[0]));
        };

        return sysUserRepository.findAll(spec, pageable).map(this::toVO);
    }

    @Transactional(rollbackFor = Exception.class)
    public User saveUser(User user) {
        // 判断用户是否存在
        User existingUser = sysUserRepository.findByusername(user.getUsername());
        if (existingUser != null) {
            throw new BusinessException("用户已存在");
        }
        // 密码加密
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        // 保存用户基本信息
        return sysUserRepository.save(user);
    }

    @Transactional(rollbackFor = Exception.class)
    public User updateUser(User user) {
        // 判断用户是否存在
        User existingUser = sysUserRepository.findByusername(user.getUsername());
        if (existingUser == null) {
            throw new BusinessException("用户不存在");
        }
        user.setId(existingUser.getId());
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        return sysUserRepository.save(user);

    }


    public void deleteUser(List<Long> userlist) {
        sysUserRepository.deleteAllById(userlist);
    }
}



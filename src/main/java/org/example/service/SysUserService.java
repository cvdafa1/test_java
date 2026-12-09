package org.example.service;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.DTO.UserCreateDTO;
import org.example.DTO.UserPageQuery;
import org.example.DTO.UserUpdateDTO;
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
    public UserVO saveUser(UserCreateDTO dto) {
        // 判断用户是否存在
        if (sysUserRepository.findByusername(dto.getUsername()) != null) {
            throw new BusinessException("用户名已存在");
        }
        if (dto.getUserNo() != null && !dto.getUserNo().isBlank()
                && sysUserRepository.existsByUserNo(dto.getUserNo())) {
            throw new BusinessException("用户编号已存在");
        }

        User user = new User();
        user.setUserNo(dto.getUserNo());
        user.setUsername(dto.getUsername());
        // 密码加密后入库，实体只存密文
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setNickname(dto.getNickname());
        user.setEmail(dto.getEmail());
        user.setPhone(dto.getPhone());
        user.setStatus(dto.getStatus() == null ? 1 : dto.getStatus());

        return toVO(sysUserRepository.save(user));
    }

    @Transactional(rollbackFor = Exception.class)
    public UserVO updateUser(UserUpdateDTO dto) {
        User existingUser = sysUserRepository.findById(dto.getId())
                .orElseThrow(() -> new BusinessException("用户不存在"));

        // 编号唯一性：被别人占用才报错
        if (dto.getUserNo() != null && !dto.getUserNo().isBlank()
                && !dto.getUserNo().equals(existingUser.getUserNo())
                && sysUserRepository.existsByUserNo(dto.getUserNo())) {
            throw new BusinessException("用户编号已存在");
        }

        // 只覆盖传入的字段，未传字段保持原值
        if (dto.getUserNo() != null && !dto.getUserNo().isBlank()) {
            existingUser.setUserNo(dto.getUserNo());
        }
        if (dto.getNickname() != null && !dto.getNickname().isBlank()) {
            existingUser.setNickname(dto.getNickname());
        }
        if (dto.getEmail() != null && !dto.getEmail().isBlank()) {
            existingUser.setEmail(dto.getEmail());
        }
        if (dto.getPhone() != null && !dto.getPhone().isBlank()) {
            existingUser.setPhone(dto.getPhone());
        }
        if (dto.getStatus() != null) {
            existingUser.setStatus(dto.getStatus());
        }
        // 密码为空表示不修改，避免把已加密的密文二次加密
        if (dto.getPassword() != null && !dto.getPassword().isBlank()) {
            existingUser.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        return toVO(sysUserRepository.save(existingUser));
    }


    public void deleteUser(List<Long> userlist) {
        sysUserRepository.deleteAllById(userlist);
    }
}



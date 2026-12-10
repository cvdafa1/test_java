package org.example.event;


import lombok.Builder;
import lombok.Getter;

@Getter
public class UserLoginEvent extends BaseEvent {

    private final Long userId;
    private final String username;
    private final String email;
    private final String phone;

    @Builder
    public UserLoginEvent(Object source, Long userId, String username,
                               String email, String phone) {
        super(source);
        this.userId = userId;
        this.username = username;
        this.email = email;
        this.phone = phone;
    }

    @Override
    public String getEventName() {
        return "用户登录";
    }
}

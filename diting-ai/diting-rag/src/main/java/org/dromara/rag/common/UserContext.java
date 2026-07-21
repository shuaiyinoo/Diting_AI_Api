package org.dromara.rag.common;

import org.dromara.system.api.model.LoginUser;

/**
 * 请求级用户上下文，基于 ThreadLocal 实现。
 * <p>
 * 主要用于 SSE 异步线程中传递已认证用户信息。
 * 请求线程中通过 {@link org.dromara.common.satoken.utils.LoginHelper#getLoginUser()} 获取用户，
 * 然后在异步线程中通过 {@link #set(LoginUser)} 重建上下文，
 * 异步任务结束后通过 {@link #clear()} 清理，防止内存泄漏。
 */
public final class UserContext {

    private static final ThreadLocal<LoginUser> CURRENT_USER = new ThreadLocal<>();

    private UserContext() {
    }

    /** 设置当前线程的用户信息（由异步任务入口调用） */
    public static void set(LoginUser user) {
        CURRENT_USER.set(user);
    }

    /** 获取当前线程的用户信息，未设置时返回 null */
    public static LoginUser get() {
        return CURRENT_USER.get();
    }

    /** 获取当前线程的用户 ID，未设置时返回 null */
    public static Long getUserId() {
        LoginUser user = CURRENT_USER.get();
        return user == null ? null : user.getUserId();
    }

    /** 清理当前线程的用户信息（异步任务结束后调用，防止内存泄漏和数据污染） */
    public static void clear() {
        CURRENT_USER.remove();
    }
}

package io.xh.app.security

import grails.gorm.transactions.ReadOnly
import io.xh.hoist.user.BaseUserService

class UserService extends BaseUserService {

    @Override
    @ReadOnly
    List<User> list(boolean activeOnly) {
        return activeOnly ? User.findAllByEnabled(true) : User.list()
    }

    @Override
    @ReadOnly
    User find(String username) {
        return User.findByEmail(username)
    }
}

package com.smartfood.persistence;
import com.smartfood.domain.user.User;


public interface UserRepository {
	void save(User user);

    User findByUsername(String username);

    User findById(String id);
}

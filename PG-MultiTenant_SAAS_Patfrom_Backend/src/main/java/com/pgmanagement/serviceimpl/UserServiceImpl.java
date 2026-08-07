package com.pgmanagement.serviceimpl;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.pgmanagement.dto.UserResponse;
import com.pgmanagement.dto.UserUpdateRequest;
import com.pgmanagement.entity.User;
import com.pgmanagement.exception.ResourceNotFoundException;
import com.pgmanagement.repository.PgRepository;
import com.pgmanagement.repository.UserRepository;
import com.pgmanagement.service.UserService;

@Service
public class UserServiceImpl implements UserService {

	private final UserRepository userRepository;
	private final PgRepository pgRepository;

	public UserServiceImpl(UserRepository userRepository, PgRepository pgRepository) {
		this.userRepository = userRepository;
		this.pgRepository = pgRepository;
	}

	private UserResponse toResponse(User user) {

		return new UserResponse(
				user.getId(),
				user.getFullName(),
				user.getEmail(),
				user.getMobile(),
				user.getRole());
	}

	@Override
	public Page<UserResponse> getAllUsers(int page, int size) {

		Pageable pageable = PageRequest.of(page, size);

		return userRepository.findAll(pageable).map(this::toResponse);
	}

	@Override
	public UserResponse getUserById(Long id) {

		User user = userRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		return toResponse(user);
	}

	@Override
	public String updateUser(Long id, UserUpdateRequest request) {

		User user = userRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		user.setFullName(request.getFullName());
		user.setMobile(request.getMobile());

		if (request.getRole() != null) {
			user.setRole(request.getRole());
		}

		userRepository.save(user);

		return "User Updated Successfully";
	}

	@Override
	public String deleteUser(Long id, String requesterEmail) {

		User user = userRepository.findById(id)
				.orElseThrow(() -> new ResourceNotFoundException("User not found"));

		if (user.getEmail().equalsIgnoreCase(requesterEmail)) {
			throw new RuntimeException("You cannot delete your own account");
		}

		if (!pgRepository.findByOwner(user).isEmpty()) {
			throw new RuntimeException(
					"Cannot delete a user who still owns PGs. Reassign or delete their PGs first.");
		}

		userRepository.delete(user);

		return "User Deleted Successfully";
	}
}

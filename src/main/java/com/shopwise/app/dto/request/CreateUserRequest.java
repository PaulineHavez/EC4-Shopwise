package com.shopwise.app.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class CreateUserRequest {

	@NotBlank @Size(max = 100)
	private String name;

	@NotBlank @Size(max = 100)
	private String lastName;

	@NotBlank @Email @Size(max = 150)
	private String email;

	@Size(max = 20)
	private String phone;

	@NotBlank @Size(min = 8, max = 255)
	private String password;

	public CreateUserRequest() {
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getLastName() {
		return lastName;
	}

	public void setLastName(String lastName) {
		this.lastName = lastName;
	}

	public String getEmail() {
		return email;
	}

	public void setEmail(String email) {
		this.email = email;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

}

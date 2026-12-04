package lt.concertsafe.api;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lt.concertsafe.security.LoginResult;
import lt.concertsafe.security.LoginService;

@RestController
public class AuthController {

	private final LoginService loginService;

	public AuthController(LoginService loginService) {
		this.loginService = loginService;
	}

	@PostMapping("/auth/login")
	public LoginResult login(@Valid @RequestBody LoginRequest request) {
		return loginService.login(request.username(), request.password());
	}

}

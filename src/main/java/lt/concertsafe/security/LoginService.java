package lt.concertsafe.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lt.concertsafe.domain.User;
import lt.concertsafe.repository.UserRepository;

/** Checks a username and password and, if they are correct, issues a token. */
@Service
public class LoginService {

	private final UserRepository userRepository;

	private final PasswordEncoder passwordEncoder;

	private final TokenService tokenService;

	public LoginService(UserRepository userRepository, PasswordEncoder passwordEncoder, TokenService tokenService) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.tokenService = tokenService;
	}

	@Transactional(readOnly = true)
	public LoginResult login(String username, String password) {
		User user = userRepository.findById(username)
			.filter(found -> passwordEncoder.matches(password, found.getPasswordHash()))
			// Same message for unknown user and wrong password, so attackers can't guess usernames.
			.orElseThrow(() -> new LoginFailedException("Wrong username or password."));

		return new LoginResult(tokenService.createToken(user), user.getTenantId(), user.getRole(),
				tokenService.getTokenLifetime().toSeconds());
	}

}

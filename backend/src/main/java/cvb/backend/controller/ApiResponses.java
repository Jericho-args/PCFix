package cvb.backend.controller;

import cvb.backend.dto.AuthDtos.ApiError;
import cvb.backend.model.User;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

final class ApiResponses {
    private ApiResponses() {}

    static ResponseEntity<ApiError> authenticationRequired() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(new ApiError("Authentication required. Please sign in again."));
    }

    static ResponseEntity<ApiError> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(new ApiError("You do not have permission to perform this action."));
    }

    static ResponseEntity<ApiError> forbiddenOrUnauthenticated(User user) {
        return user == null ? authenticationRequired() : forbidden();
    }
}

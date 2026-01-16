# Auth + API Gateway Service

This service combines authentication and API gateway functionality for the Who Is That family tree application.

## Features

### Authentication
- User registration (`POST /auth/register`)
- User login (`POST /auth/login`)
- JWT-based authentication
- Public endpoints for auth routes

### API Gateway
- Routes requests starting with `/api/v1/core/**` to downstream services
- JWT authentication required for all gateway routes
- Transparent request/response forwarding
- Preserves HTTP method, headers, query parameters, and body

## Configuration

### Application Properties
```yaml
gateway:
  core-service-base-url: https://core-service-domain.com
```

### Environment Variables
- `GATEWAY_CORE_SERVICE_BASE_URL`: Target URL for core service routing

## API Endpoints

### Public Endpoints (No JWT Required)
- `POST /auth/register` - User registration
- `POST /auth/login` - User login
- `GET /public` - Public test endpoint
- Swagger UI endpoints

### Gateway Routes (JWT Required)
All requests starting with `/api/v1/core/**` are:
1. Validated for JWT authentication
2. Forwarded to: `${gateway.core-service-base-url}/api/v1/core/**`

Example:
```
GET /api/v1/core/family/tree
→ Forwarded to: https://core-service-domain.com/api/v1/core/family/tree
```

## Request Flow

### Gateway Routes
1. Request arrives at gateway service
2. JWT token is validated
3. Request is forwarded to downstream service
4. Response from downstream service is returned to client

### Auth Routes
1. Request arrives at gateway service
2. No JWT validation required
3. Request is processed by auth controller
4. Response returned to client

## Error Handling

- **401 Unauthorized**: Missing or invalid JWT token
- **403 Forbidden**: JWT token validation failed
- **502 Bad Gateway**: Downstream service unavailable or error

## Implementation Details

### Components
- `GatewayFilter`: Handles routing and JWT validation for gateway routes
- `JwtAuthFilter`: Handles JWT validation for non-gateway protected routes
- `GatewayProperties`: Configuration properties for downstream service URLs
- `AuthController`: Handles user registration and login

### Filter Order
1. `GatewayFilter` (highest precedence) - handles `/api/v1/core/**` routes
2. `JwtAuthFilter` - handles other protected routes

### Security
- JWT tokens are validated using existing `JwtUtil` class
- Authorization header is forwarded to downstream services
- Sensitive headers (like Host) are filtered during forwarding

## Testing

Run the basic test suite:
```bash
mvn test
```

The tests verify:
- JWT token generation and validation
- Gateway routing logic
- Authentication endpoint accessibility

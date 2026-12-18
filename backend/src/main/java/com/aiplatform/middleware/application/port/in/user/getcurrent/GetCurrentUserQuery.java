package com.aiplatform.middleware.application.port.in.user.getcurrent;

import com.aiplatform.middleware.domain.user.UserId;

public record GetCurrentUserQuery(UserId userId) {}
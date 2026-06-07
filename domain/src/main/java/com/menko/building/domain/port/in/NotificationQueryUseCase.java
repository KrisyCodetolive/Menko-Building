package com.menko.building.domain.port.in;

import com.menko.building.domain.model.Notification;
import com.menko.building.domain.valueobject.PageRequest;
import com.menko.building.domain.valueobject.PageResult;

public interface NotificationQueryUseCase {

    PageResult<Notification> listByUser(Long userId, Boolean lue, PageRequest pageRequest);

    long countUnread(Long userId);
}

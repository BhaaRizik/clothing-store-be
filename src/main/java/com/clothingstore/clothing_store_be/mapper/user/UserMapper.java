package com.clothingstore.clothing_store_be.mapper.user;

import com.clothingstore.clothing_store_be.dto.admin.AdminProfileResponse;
import com.clothingstore.clothing_store_be.model.user.User;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserMapper {

    AdminProfileResponse toAdminProfileResponse(User user);
}

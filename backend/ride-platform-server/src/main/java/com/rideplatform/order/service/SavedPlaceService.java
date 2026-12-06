package com.rideplatform.order.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.rideplatform.order.dto.SavedPlaceRequest;
import com.rideplatform.order.dto.SavedPlaceResponse;
import com.rideplatform.order.entity.SavedPlace;
import com.rideplatform.order.mapper.SavedPlaceMapper;
import com.rideplatform.user.security.AuthenticatedUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class SavedPlaceService {

    private final SavedPlaceMapper savedPlaceMapper;

    public SavedPlaceService(SavedPlaceMapper savedPlaceMapper) {
        this.savedPlaceMapper = savedPlaceMapper;
    }

    public List<SavedPlaceResponse> list(AuthenticatedUser passenger) {
        return savedPlaceMapper.selectList(new LambdaQueryWrapper<SavedPlace>()
                        .eq(SavedPlace::getPassengerUserId, passenger.id())
                        .orderByAsc(SavedPlace::getId))
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SavedPlaceResponse save(SavedPlaceRequest request, AuthenticatedUser passenger) {
        String label = request.label().trim();
        SavedPlace place = savedPlaceMapper.selectOne(new LambdaQueryWrapper<SavedPlace>()
                .eq(SavedPlace::getPassengerUserId, passenger.id())
                .eq(SavedPlace::getLabel, label)
                .last("LIMIT 1"));
        LocalDateTime now = LocalDateTime.now();
        if (place == null) {
            place = new SavedPlace();
            place.setPassengerUserId(passenger.id());
            place.setLabel(label);
            place.setCreatedAt(now);
        }
        place.setName(request.name().trim());
        place.setAddress(request.address() == null ? "" : request.address().trim());
        place.setLatitude(request.latitude());
        place.setLongitude(request.longitude());
        place.setUpdatedAt(now);
        if (place.getId() == null) {
            savedPlaceMapper.insert(place);
        } else {
            savedPlaceMapper.updateById(place);
        }
        return toResponse(place);
    }

    public void delete(Long id, AuthenticatedUser passenger) {
        savedPlaceMapper.delete(new LambdaQueryWrapper<SavedPlace>()
                .eq(SavedPlace::getId, id)
                .eq(SavedPlace::getPassengerUserId, passenger.id()));
    }

    private SavedPlaceResponse toResponse(SavedPlace place) {
        return new SavedPlaceResponse(
                place.getId(),
                place.getLabel(),
                place.getName(),
                place.getAddress(),
                place.getLatitude(),
                place.getLongitude()
        );
    }
}

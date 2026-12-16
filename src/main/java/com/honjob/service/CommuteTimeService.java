package com.honjob.service;

import com.honjob.dto.Coordinate;
import com.honjob.entity.Job;
import com.honjob.entity.User;

import org.springframework.stereotype.Service;

@Service
public class CommuteTimeService {

    private final GeocodingService geocodingService;
    private final TransitService transitService;

    public CommuteTimeService(
            GeocodingService geocodingService,
            TransitService transitService
    ) {
        this.geocodingService = geocodingService;
        this.transitService = transitService;
    }

    public Coordinate getDepartureCoordinate(User user) {

        String departureAddress = user.getDepartureAddress();

        if (departureAddress == null || departureAddress.isBlank()) {
            departureAddress = user.getLocation();
        }

        if (departureAddress == null || departureAddress.isBlank()) {
            return null;
        }

        return geocodingService.getCoordinate(departureAddress);
    }

    public Integer calculateCommuteTime(
            Coordinate departureCoordinate,
            Job job
    ) {

        if (departureCoordinate == null
                || job.getLatitude() == null
                || job.getLongitude() == null) {
            return null;
        }

        Integer commuteTime = transitService.getTransitTime(
                departureCoordinate.getLongitude(),
                departureCoordinate.getLatitude(),
                job.getLongitude().doubleValue(),
                job.getLatitude().doubleValue()
        );

        if (commuteTime == null || commuteTime <= 0) {
            return null;
        }

        return commuteTime;
    }
}
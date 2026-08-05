package com.spacebook.service;

import com.spacebook.domain.Favorite;
import com.spacebook.domain.Space;
import com.spacebook.domain.User;
import com.spacebook.dto.FavoriteDto;
import com.spacebook.dto.PaginatedResponse;
import com.spacebook.repository.FavoriteRepository;
import com.spacebook.repository.SpaceRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Application service for managing a guest's favorited (saved) spaces.
 */
@Service
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final SpaceRepository spaceRepository;
    private final SpaceService spaceService;

    public FavoriteService(FavoriteRepository favoriteRepository,
                            SpaceRepository spaceRepository,
                            SpaceService spaceService) {
        this.favoriteRepository = favoriteRepository;
        this.spaceRepository = spaceRepository;
        this.spaceService = spaceService;
    }

    /**
     * Retrieves a user's favorited spaces, most recently saved first.
     *
     * @param user the favoriting user
     * @return a paginated response of favorites
     */
    @Transactional(readOnly = true)
    public PaginatedResponse<FavoriteDto> getFavorites(User user, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Favorite> favoritePage = favoriteRepository.findByUserIdOrderByCreatedAtDesc(user.getId(), pageable);

        List<FavoriteDto> dtos = favoritePage.getContent().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());

        String nextCursor = favoritePage.hasNext() ? String.valueOf(page + 1) : null;

        return PaginatedResponse.<FavoriteDto>builder()
                .items(dtos)
                .cursor(nextCursor)
                .hasMore(favoritePage.hasNext())
                .build();
    }

    /**
     * Retrieves the IDs of all spaces a user has favorited, for lightweight toggle-state lookups.
     *
     * @param user the favoriting user
     * @return the favorited space IDs
     */
    @Transactional(readOnly = true)
    public List<UUID> getFavoriteSpaceIds(User user) {
        return favoriteRepository.findSpaceIdsByUserId(user.getId());
    }

    /**
     * Saves a space to a user's favorites.
     *
     * @param user    the favoriting user
     * @param spaceId the space identifier
     * @return the created favorite
     * @throws IllegalArgumentException if no space matches the identifier
     * @throws IllegalStateException    if the space is already favorited
     */
    @Transactional
    public FavoriteDto addFavorite(User user, UUID spaceId) {
        Space space = spaceRepository.findById(spaceId)
                .orElseThrow(() -> new IllegalArgumentException("Space not found with id: " + spaceId));

        if (favoriteRepository.existsByUserIdAndSpaceId(user.getId(), spaceId)) {
            throw new IllegalStateException("Space already favorited");
        }

        Favorite favorite = Favorite.builder()
                .user(user)
                .space(space)
                .build();

        Favorite saved = favoriteRepository.save(favorite);
        return convertToDto(saved);
    }

    /**
     * Removes a space from a user's favorites.
     *
     * @param user    the favoriting user
     * @param spaceId the space identifier
     * @throws IllegalArgumentException if the space is not currently favorited by the user
     */
    @Transactional
    public void removeFavorite(User user, UUID spaceId) {
        if (!favoriteRepository.existsByUserIdAndSpaceId(user.getId(), spaceId)) {
            throw new IllegalArgumentException("Favorite not found for space id: " + spaceId);
        }
        favoriteRepository.deleteByUserIdAndSpaceId(user.getId(), spaceId);
    }

    private FavoriteDto convertToDto(Favorite favorite) {
        return FavoriteDto.builder()
                .id(favorite.getId())
                .spaceId(favorite.getSpace().getId())
                .space(spaceService.convertToDto(favorite.getSpace()))
                .createdAt(favorite.getCreatedAt())
                .build();
    }
}

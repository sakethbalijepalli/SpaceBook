package com.spacebook.service;

import com.spacebook.domain.Favorite;
import com.spacebook.domain.Space;
import com.spacebook.domain.User;
import com.spacebook.domain.UserRole;
import com.spacebook.dto.FavoriteDto;
import com.spacebook.dto.PaginatedResponse;
import com.spacebook.dto.SpaceDto;
import com.spacebook.repository.FavoriteRepository;
import com.spacebook.repository.SpaceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FavoriteServiceTest {

    @Mock
    private FavoriteRepository favoriteRepository;

    @Mock
    private SpaceRepository spaceRepository;

    @Mock
    private SpaceService spaceService;

    @InjectMocks
    private FavoriteService favoriteService;

    private User guest;
    private User host;
    private Space space;
    private UUID spaceId;

    @BeforeEach
    void setUp() {
        guest = User.builder()
                .id(UUID.randomUUID())
                .phone("+919876543210")
                .fullName("Guest User")
                .role(UserRole.GUEST)
                .verified(true)
                .build();

        host = User.builder()
                .id(UUID.randomUUID())
                .phone("+919999999999")
                .fullName("Host User")
                .role(UserRole.HOST)
                .verified(true)
                .build();

        spaceId = UUID.randomUUID();
        space = Space.builder()
                .id(spaceId)
                .host(host)
                .title("Creative Space")
                .active(true)
                .build();
    }

    @Test
    void addFavorite_success_shouldSaveFavorite() {
        when(spaceRepository.findById(spaceId)).thenReturn(Optional.of(space));
        when(favoriteRepository.existsByUserIdAndSpaceId(guest.getId(), spaceId)).thenReturn(false);
        when(favoriteRepository.save(any(Favorite.class))).thenAnswer(i -> {
            Favorite f = i.getArgument(0);
            f.setId(UUID.randomUUID());
            return f;
        });
        when(spaceService.convertToDto(space)).thenReturn(SpaceDto.builder().id(spaceId).title("Creative Space").build());

        FavoriteDto result = favoriteService.addFavorite(guest, spaceId);

        assertNotNull(result);
        assertEquals(spaceId, result.getSpaceId());
        verify(favoriteRepository, times(1)).save(any(Favorite.class));
    }

    @Test
    void addFavorite_spaceNotFound_shouldThrowException() {
        when(spaceRepository.findById(spaceId)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> favoriteService.addFavorite(guest, spaceId));
        verify(favoriteRepository, never()).save(any(Favorite.class));
    }

    @Test
    void addFavorite_alreadyFavorited_shouldThrowException() {
        when(spaceRepository.findById(spaceId)).thenReturn(Optional.of(space));
        when(favoriteRepository.existsByUserIdAndSpaceId(guest.getId(), spaceId)).thenReturn(true);

        assertThrows(IllegalStateException.class, () -> favoriteService.addFavorite(guest, spaceId));
        verify(favoriteRepository, never()).save(any(Favorite.class));
    }

    @Test
    void removeFavorite_success_shouldDelete() {
        when(favoriteRepository.existsByUserIdAndSpaceId(guest.getId(), spaceId)).thenReturn(true);

        favoriteService.removeFavorite(guest, spaceId);

        verify(favoriteRepository, times(1)).deleteByUserIdAndSpaceId(guest.getId(), spaceId);
    }

    @Test
    void removeFavorite_notFound_shouldThrowException() {
        when(favoriteRepository.existsByUserIdAndSpaceId(guest.getId(), spaceId)).thenReturn(false);

        assertThrows(IllegalArgumentException.class, () -> favoriteService.removeFavorite(guest, spaceId));
        verify(favoriteRepository, never()).deleteByUserIdAndSpaceId(any(UUID.class), any(UUID.class));
    }

    @Test
    void getFavorites_shouldReturnPaginatedResponse() {
        Favorite favorite = Favorite.builder()
                .id(UUID.randomUUID())
                .user(guest)
                .space(space)
                .build();

        Page<Favorite> page = new PageImpl<>(Collections.singletonList(favorite));
        when(favoriteRepository.findByUserIdOrderByCreatedAtDesc(eq(guest.getId()), any(Pageable.class))).thenReturn(page);
        when(spaceService.convertToDto(space)).thenReturn(SpaceDto.builder().id(spaceId).title("Creative Space").build());

        PaginatedResponse<FavoriteDto> result = favoriteService.getFavorites(guest, 0, 10);

        assertNotNull(result);
        assertEquals(1, result.getItems().size());
        assertEquals(spaceId, result.getItems().get(0).getSpaceId());
        assertFalse(result.isHasMore());
    }

    @Test
    void getFavoriteSpaceIds_shouldReturnIds() {
        List<UUID> ids = List.of(spaceId);
        when(favoriteRepository.findSpaceIdsByUserId(guest.getId())).thenReturn(ids);

        List<UUID> result = favoriteService.getFavoriteSpaceIds(guest);

        assertEquals(ids, result);
    }
}

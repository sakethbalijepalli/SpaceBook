package com.spacebook.config;

import com.spacebook.domain.*;
import com.spacebook.repository.AvailabilityWindowRepository;
import com.spacebook.repository.ReviewRepository;
import com.spacebook.repository.SpaceRepository;
import com.spacebook.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final SpaceRepository spaceRepository;
    private final AvailabilityWindowRepository availabilityWindowRepository;
    private final ReviewRepository reviewRepository;

    public DataInitializer(UserRepository userRepository,
                           SpaceRepository spaceRepository,
                           AvailabilityWindowRepository availabilityWindowRepository,
                           ReviewRepository reviewRepository) {
        this.userRepository = userRepository;
        this.spaceRepository = spaceRepository;
        this.availabilityWindowRepository = availabilityWindowRepository;
        this.reviewRepository = reviewRepository;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (userRepository.count() > 0) {
            // Already seeded
            return;
        }

        // 1. Create Users
        User guest = User.builder()
                .phone("+919876543210")
                .fullName("Saketh Balijepalli")
                .email("saketh@spacebook.in")
                .role(UserRole.GUEST)
                .verified(true)
                .build();
        userRepository.save(guest);

        User host = User.builder()
                .phone("+919999999999")
                .fullName("Aditya Sharma")
                .email("aditya@spacebook.in")
                .role(UserRole.HOST)
                .verified(true)
                .build();
        userRepository.save(host);

        User admin = User.builder()
                .phone("+919000000000")
                .fullName("SpaceBook Admin")
                .email("admin@spacebook.in")
                .role(UserRole.ADMIN)
                .verified(true)
                .build();
        userRepository.save(admin);

        // 2. Create Spaces
        Space space1 = Space.builder()
                .host(host)
                .title("Sensation Dance Studio")
                .description("Sleek, wood-floored dance studio perfect for choreography rehearsals, video shoots, and dance workshops. Complete with mirrors, sound systems, and mood lighting.")
                .category(SpaceCategory.DANCE_STUDIO)
                .city(City.BANGALORE)
                .address("100 Feet Road, Indiranagar, Bangalore, Karnataka")
                .pricePerHour(150000) // ₹1,500 in paise
                .minHours(2)
                .maxCapacity(25)
                .amenities(Arrays.asList("WiFi", "AC", "Sound System"))
                .photoUrls(Arrays.asList(
                        "https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=800&auto=format&fit=crop",
                        "https://images.unsplash.com/photo-1547153760-18fc86324498?w=800&auto=format&fit=crop"
                ))
                .coverPhotoUrl("https://images.unsplash.com/photo-1508700115892-45ecd05ae2ad?w=800&auto=format&fit=crop")
                .rules("No street shoes allowed on the wooden dance floor. No smoking or alcohol inside the studio premises.")
                .active(true)
                .approved(true)
                .averageRating(4.8)
                .reviewCount(1)
                .build();

        Space space2 = Space.builder()
                .host(host)
                .title("Decibel Music Rehearsal Room")
                .description("Fully soundproofed rehearsal space equipped with a drum kit, guitar/bass amplifiers, and multi-channel sound mixing board. Ideal for bands and solo musicians.")
                .category(SpaceCategory.MUSIC_REHEARSAL)
                .city(City.MUMBAI)
                .address("Link Road, Andheri West, Mumbai, Maharashtra")
                .pricePerHour(120000) // ₹1,200 in paise
                .minHours(1)
                .maxCapacity(8)
                .amenities(Arrays.asList("WiFi", "Sound System", "Dynamic Mics"))
                .photoUrls(Arrays.asList(
                        "https://images.unsplash.com/photo-1598488035139-bdbb2231ce04?w=800&auto=format&fit=crop"
                ))
                .coverPhotoUrl("https://images.unsplash.com/photo-1598488035139-bdbb2231ce04?w=800&auto=format&fit=crop")
                .rules("Pack in, pack out. Reset faders on the mixer when leaving. Respect the gear.")
                .active(true)
                .approved(true)
                .averageRating(5.0)
                .reviewCount(2)
                .build();

        Space space3 = Space.builder()
                .host(host)
                .title("Visual Light Photography Studio")
                .description("Premium photography studio with multiple cyclorama wall backgrounds, professional strobe lighting setups, and softboxes. Large windows provide beautiful ambient light.")
                .category(SpaceCategory.PHOTOGRAPHY_STUDIO)
                .city(City.HYDERABAD)
                .address("Road No. 36, Jubilee Hills, Hyderabad, Telangana")
                .pricePerHour(200000) // ₹2,000 in paise
                .minHours(3)
                .maxCapacity(15)
                .amenities(Arrays.asList("WiFi", "AC", "Softboxes"))
                .photoUrls(Arrays.asList(
                        "https://images.unsplash.com/photo-1516035069371-29a1b244cc32?w=800&auto=format&fit=crop"
                ))
                .coverPhotoUrl("https://images.unsplash.com/photo-1516035069371-29a1b244cc32?w=800&auto=format&fit=crop")
                .rules("Handle background paper rolls with care. Damage fee applies for soiled paper backdrops.")
                .active(true)
                .approved(true)
                .averageRating(4.5)
                .reviewCount(2)
                .build();

        Space space4 = Space.builder()
                .host(host)
                .title("Stellar Podcast Studio")
                .description("Acoustically treated podcast room with Shure SM7B microphones, Rodecaster Pro mixer, and video podcast camera capabilities. Perfect for interviews, voiceovers, and recording.")
                .category(SpaceCategory.PODCAST_STUDIO)
                .city(City.DELHI_NCR)
                .address("Sector 45, Gurugram, Delhi NCR")
                .pricePerHour(100000) // ₹1,000 in paise
                .minHours(1)
                .maxCapacity(4)
                .amenities(Arrays.asList("WiFi", "AC", "Dynamic Mics", "Sound System"))
                .photoUrls(Arrays.asList(
                        "https://images.unsplash.com/photo-1478737270239-2f02b77fc618?w=800&auto=format&fit=crop"
                ))
                .coverPhotoUrl("https://images.unsplash.com/photo-1478737270239-2f02b77fc618?w=800&auto=format&fit=crop")
                .rules("No food or open drink containers near the mic console. Keep voice levels adjusted to green.")
                .active(true)
                .approved(true)
                .averageRating(0.0)
                .reviewCount(0)
                .build();

        spaceRepository.saveAll(Arrays.asList(space1, space2, space3, space4));

        // 3. Create Availability Windows (Mon - Sun, 09:00 - 21:00) for all spaces
        List<Space> spaces = Arrays.asList(space1, space2, space3, space4);
        for (Space space : spaces) {
            for (DayOfWeek day : DayOfWeek.values()) {
                AvailabilityWindow window = AvailabilityWindow.builder()
                        .space(space)
                        .dayOfWeek(day)
                        .openTime(LocalTime.of(9, 0))
                        .closeTime(LocalTime.of(21, 0))
                        .build();
                availabilityWindowRepository.save(window);
            }
        }
    }
}

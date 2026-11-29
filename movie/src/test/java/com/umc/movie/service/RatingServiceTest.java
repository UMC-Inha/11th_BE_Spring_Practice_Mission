package com.umc.movie.service;

import com.umc.movie.dto.req.CreateRatingRequest;
import com.umc.movie.dto.req.UpdateRatingRequest;
import com.umc.movie.entity.Member;
import com.umc.movie.entity.Rating;
import com.umc.movie.exception.ApiException;
import com.umc.movie.repository.MemberRepository;
import com.umc.movie.repository.RatingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
public class RatingServiceTest {

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private RatingRepository ratingRepository;

    @InjectMocks
    private RatingService ratingService;

    private final Member member = Member.builder()
            .email("challenger@umc.com")
            .password("암호화된비밀번호")
            .nickname("영화조아")
            .build();

    private final Member member2 = Member.builder()
            .email("challenger2@umc.com")
            .password("암호화된비밀번호")
            .nickname("영화조아2")
            .build();

    private final Rating rating = Rating.builder()
            .member(member)
            .movieId(550L)
            .score(5)
            .comment("굿")
            .build();

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(member, "memberId", 1L);
        ReflectionTestUtils.setField(member2, "memberId", 2L);
    }

    @Test
    @DisplayName("같은 영화에 평점을 중복 등록하면 RATING409_1 예외를 던지고 저장하지 않는다.")
    void createRatingWhenDuplicated(){
        given(memberRepository.findById(1L)).willReturn(Optional.of(member));
        given(ratingRepository.existsByMember_MemberIdAndMovieId(1L, 550L)).willReturn(true);

        assertThatThrownBy(() -> ratingService.create(1L, new CreateRatingRequest(550L, 5, "굿")))
                .isInstanceOf(ApiException.class)
                .hasMessage("이미 이 영화에 평점을 남기셨습니다.");

        verify(ratingRepository, never()).save(any(Rating.class));
    }

    @Test
    @DisplayName("타인의 평점을 수정하면 RATING403_1 예외를 던지고 저장하지 않는다.")
    void updateRatingWhenNotOwner(){
        given(ratingRepository.findById(1L)).willReturn(Optional.of(rating));


        assertThatThrownBy(() -> ratingService.update(member2.getMemberId(), 1L, new UpdateRatingRequest(550L, 1, "별로")))
                .isInstanceOf(ApiException.class)
                .hasMessage("본인이 작성한 평점만 수정하거나 삭제할 수 있습니다.");
        assertThat(rating.getScore()).isEqualTo(5);
        assertThat(rating.getComment()).isEqualTo("굿");
        verify(ratingRepository, never()).save(any(Rating.class));
    }
}

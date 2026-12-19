package com.umc.movie.service;

import com.umc.movie.dto.CreateRatingRequest;
import com.umc.movie.dto.UpdateRatingRequest;
import com.umc.movie.entity.Member;
import com.umc.movie.entity.Rating;
import com.umc.movie.exception.ApiException;
import com.umc.movie.repository.MemberRepository;
import com.umc.movie.repository.RatingRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RatingServiceTest {

    @Mock
    private RatingRepository ratingRepository;

    @Mock
    private MemberRepository memberRepository;

    @Mock
    private Member member;

    @InjectMocks
    private RatingService ratingService;

    @Test
    @DisplayName("같은 영화에 평점을 중복 등록하면 RATING409_1 예외가 발생한다")
    void createRatingWhenDuplicated() {
        // given: 같은 회원이 같은 영화에 이미 평점을 등록한 상황
        given(memberRepository.findById(1L))
                .willReturn(Optional.of(member));
        given(ratingRepository.existsByMember_MemberIdAndMovieId(1L, 550L))
                .willReturn(true);

        // when: 같은 영화에 평점을 다시 등록
        ApiException exception = assertThrows(ApiException.class,
                () -> ratingService.create(
                        1L, new CreateRatingRequest(550L, 5, "재미있는 영화")));

        // then: 중복 등록 예외가 발생하고 저장하지 않는다
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(exception.getCode()).isEqualTo("RATING409_1");

        verify(ratingRepository, never()).save(any(Rating.class));
    }

    @Test
    @DisplayName("다른 회원의 평점을 수정하면 RATING403_1 예외가 발생한다")
    void updateRatingWhenNotOwner() {
        // given: 회원 2번이 작성한 평점이 존재하는 상황
        given(member.getMemberId()).willReturn(2L);

        Rating rating = Rating.builder()
                .member(member)
                .movieId(550L)
                .score(5)
                .comment("재미있는 영화")
                .build();

        given(ratingRepository.findById(1L))
                .willReturn(Optional.of(rating));

        // when: 회원 1번이 회원 2번의 평점을 수정
        ApiException exception = assertThrows(ApiException.class,
                () -> ratingService.update(
                        1L, 1L, new UpdateRatingRequest(3, "수정한 후기")));

        // then: 권한 예외가 발생하고 수정 내용을 저장하지 않는다
        assertThat(exception.getStatus()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(exception.getCode()).isEqualTo("RATING403_1");

        verify(ratingRepository, never()).saveAndFlush(any(Rating.class));
    }
}
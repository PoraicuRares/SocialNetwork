package com.lab.service;

import com.lab.domain.*;
import com.lab.exceptions.ServiceException;
import com.lab.repository.PagingRepository;
import com.lab.repository.Repository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests for {@link FriendshipRequestService}. The three repositories are Mockito mocks,
 * so the tests do not use the database or the files. The real {@link UserService} and
 * {@link FriendshipService} are built on top of the mocked repositories.
 */
@ExtendWith(MockitoExtension.class)
public class FriendshipRequestServiceTest {
    @Mock
    private Repository<Long , FriendshipRequest> requestRepository;
    @Mock
    private Repository<Tuple<Long,  Long>, Friendship> friendshipRepository;
    @Mock
    private PagingRepository<Long , User> userPagingRepository;

    private FriendshipRequestService requestService;

    @BeforeEach
    void setUp(){
        UserService userService = new UserService(userPagingRepository);
        FriendshipService friendshipService = new FriendshipService(friendshipRepository);
        requestService = new FriendshipRequestService(requestRepository,friendshipService,userService);
    }

    @Test
    void sendRequestToYourselfThrows(){
        when(userPagingRepository.findOne(1L)).thenReturn(Optional.of(user(1L)));
        ServiceException exception = assertThrows(ServiceException.class,
                () -> requestService.sendRequest(1L ,1L));
        assertEquals("You cannot send a friendship request to yourself" , exception.getMessage());
        verify(requestRepository,never()).save(any());
    }

    @Test
    void sendDuplicatePendingRequestThrows(){
        when(userPagingRepository.findOne(1L)).thenReturn(Optional.of(user(1L)));
        when(userPagingRepository.findOne(2L)).thenReturn(Optional.of(user(2L)));

        FriendshipRequest existing  = new FriendshipRequest(5L , 1L , 2L,
                FriendshipRequestStatus.PENDING, LocalDateTime.now().minusDays(1));
        when(requestRepository.stream()).thenAnswer(invocation -> Stream.of(existing));
        ServiceException exception = assertThrows(ServiceException.class,
                () -> requestService.sendRequest(1L, 2L));
        assertEquals("There is already a pending request between users 1 and 2" , exception.getMessage());
        verify(requestRepository,never()).save(any());

    }

    @Test
    void approveChangesStatusAndSavesFriendship(){
        FriendshipRequest request = pendingRequest(10L , 1L,2L);
        when(requestRepository.findOne(10L)).thenReturn(Optional.of(request));
        FriendshipRequest result = requestService.approve(10L,2L);
        assertEquals(FriendshipRequestStatus.APPROVED , result.getStatus());
        verify(friendshipRepository).save(argThat(friendship->
                friendship.getId().getLeft().equals(1L) &&
                friendship.getId().getRight().equals(2L)));
        verify(requestRepository).update(request);
    }

    @Test
    void rejectChangesStatusAndDoesNotSaveFriendship(){
        FriendshipRequest request = pendingRequest(10L , 1L , 2L);
        when(requestRepository.findOne(10L)).thenReturn(Optional.of(request));
        FriendshipRequest result = requestService.reject(10L , 2L);
        assertEquals(FriendshipRequestStatus.REJECTED , result.getStatus());
        verify(friendshipRepository,never()).save(any());
        verify(requestRepository).update(request);
    }
    private User user(Long id){
        return new User(id , "First" , "Last" , LocalDate.of(2000 , 1 , 1) , "user"  +id +"@example.com",
                "username" , "hash");
    }

    private FriendshipRequest pendingRequest(Long id , Long fromId,Long toId){
        return new FriendshipRequest(id , fromId , toId , FriendshipRequestStatus.PENDING
            ,LocalDateTime.now().minusHours(1));
    }
}

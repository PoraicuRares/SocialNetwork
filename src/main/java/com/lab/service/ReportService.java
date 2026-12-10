package com.lab.service;

import com.lab.domain.*;
import com.lab.dto.*;

import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Computes the reports shown to the current user. Every result is a list of records,
 * calculated with streams from the data of the other services.
 */
public class ReportService {
    private final FriendshipService friendshipService;
    private final UserService userService;
    private final FriendshipRequestService requestService;

    public ReportService(FriendshipService friendshipService, UserService userService, FriendshipRequestService requestService) {
        this.friendshipService = friendshipService;
        this.userService = userService;
        this.requestService = requestService;
    }

    /**
     * Builds the history of a user in a period: the friendships created and the requests
     * sent and received, sorted chronologically
     *
     * @param currentUserId the id of the current user
     * @param range         the period of the report
     * @return the events of the user in the period, oldest first; empty if there are none
     */
    public List<HistoryEvent> history(Long currentUserId, DataRange range) {
        Map<Long, User> users = userService.stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        return Stream.concat(friendshipEntries(currentUserId, range, users), requestEntries(currentUserId, range, users))
                .sorted(Comparator.comparing(HistoryEvent::date))
                .toList();
    }


    /**
     * Returns the users with the most friends; users with the same number of friends
     * are ordered by name
     *
     * @param n how many users to return
     * @return at most n users with their number of friends, the user with the most friends first
     */
    public List<UserStat> getTopUsers(int n) {
        var friends = friendsByUser();
        return userService.stream()
                .map(u -> new UserStat(u, friends.getOrDefault(u.getId(), Set.of()).size()))
                .sorted(Comparator.comparing(UserStat::friendCount).reversed()
                        .thenComparing(s -> s.user().getLastName())
                        .thenComparing(s -> s.user().getFirstName()))
                .limit(n)
                .toList();
    }

    /**
     * Suggests friends for a user: the friends of their friends who are not already their friends.
     * The number of common friends of a suggested user is the number of the current user's friends
     * who are also friends with the suggested user
     *
     * @param currentUserId the id of the current user
     * @return the suggestions, the one with the most common friends first;
     * empty if the user has no friends or all friends of their friends are already their friends
     */
    public List<FriendSuggestion> getFriendSuggestions(Long currentUserId) {
        var friends = friendsByUser();
        Set<Long> myFriends = friends.getOrDefault(currentUserId, Set.of());
        Map<Long, User> users = userService.stream()
                .collect(Collectors.toMap(User::getId, u -> u));
        return myFriends.stream()
                .flatMap(friendId -> friends.get(friendId).stream())
                .filter(id -> !id.equals(currentUserId) && !myFriends.contains(id))
                .collect(Collectors.groupingBy(id -> id, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new FriendSuggestion(users.get(e.getKey()), e.getValue()))
                .sorted(Comparator.comparingLong(FriendSuggestion::commonFriends).reversed())
                .toList();
    }


    /**
     * Counts the friendships of a user created in every month.
     * Only the months in which at least one friendship was created are included.
     *
     * @param currentUserId the id of the current user
     * @return one entry for every month with new friendships, oldest month first;
     * empty if the user has no friends
     */
    public List<MonthCount> friendshipyByMonth(Long currentUserId) {
        return friendshipService.stream()
                .filter(f -> f.getId().getLeft().equals(currentUserId) || f.getId().getRight().equals(currentUserId))
                .collect(Collectors.groupingBy(f -> YearMonth.from(f.getDate()), Collectors.counting()))
                .entrySet().stream()
                .map(e -> new MonthCount(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(MonthCount::month))
                .toList();
    }

    /**
     * Counts the friendship requests of a user for every status.
     * Both the requests sent and the requests received by the user are counted.
     *
     * @param currentUserId the id of the current user
     * @return one entry for every status, in the order of {@link FriendshipRequestStatus};
     * a status without requests has the count 0
     */
    public List<StatusCount> requestByStatus(Long currentUserId) {
        Map<FriendshipRequestStatus, Long> collect = requestService.stream()
                .filter(req -> req.getFromId().equals(currentUserId) || req.getToId().equals(currentUserId))
                .collect(Collectors.groupingBy(FriendshipRequest::getStatus, Collectors.counting()));
        return Arrays.stream(FriendshipRequestStatus.values())
                .map(s -> new StatusCount(s, collect.getOrDefault(s, 0L)))
                .toList();
    }

    private Stream<HistoryEvent> friendshipEntries(Long currentUserId, DataRange range, Map<Long, User> users) {
        return friendshipService.stream()
                .filter(f -> f.getId().getLeft().equals(currentUserId) || f.getId().getRight().equals(currentUserId))
                .filter(f -> range.contains(f.getDate()))
                .map(f -> new HistoryEvent(f.getDate(), HistoryType.FRIENDSHIP,
                        users.get(getOtherID(currentUserId, f)),
                        null));
    }

    private Stream<HistoryEvent> requestEntries(Long currentUserId, DataRange range, Map<Long, User> users) {
        return requestService.stream()
                .filter(req -> req.getToId().equals(currentUserId) || req.getFromId().equals(currentUserId))
                .filter(req -> range.contains(req.getDate()))
                .map(req -> req.getFromId().equals(currentUserId)
                        ? new HistoryEvent(req.getDate(), HistoryType.REQUEST_SENT, users.get(req.getToId()), req.getStatus())
                        : new HistoryEvent(req.getDate(), HistoryType.REQUEST_RECEIVED, users.get(req.getFromId()), req.getStatus()));
    }


    private Long getOtherID(Long id, Friendship friendship) {
        return friendship.getId().getLeft().equals(id) ? friendship.getId().getRight() : friendship.getId().getLeft();
    }

    private Map<Long, Set<Long>> friendsByUser() {
        return friendshipService.stream()
                .flatMap(f -> Stream.of(
                        new Tuple<>(f.getId().getLeft(), f.getId().getRight()),
                        new Tuple<>(f.getId().getRight(), f.getId().getLeft())
                ))
                .collect(Collectors.groupingBy(Tuple::getLeft,
                        Collectors.mapping(Tuple::getRight, Collectors.toSet())));
    }
}

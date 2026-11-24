package com.xishi.helper.service;

import com.xishi.helper.entity.Game;
import com.xishi.helper.repository.GameRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class GameService {

    private final GameRepository gameRepository;

    public GameService(GameRepository gameRepository) {
        this.gameRepository = gameRepository;
    }

    public List<Game> getGames() {
        return gameRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Tool(name = "getRecommendGames", description = "根据参与人数、是否有长辈、游戏标签等条件，推荐合适的婚礼娱乐游戏。推荐结果会包含所需道具和游戏规则，且均为文明安全游戏。")
    public List<Game> getRecommendGames(
            @ToolParam(required = false, description = "参与人数") Integer peopleCount,
            @ToolParam(required = false, description = "是否有长辈参与，有长辈时只推荐安全且适老的游戏") Boolean hasElders,
            @ToolParam(required = false, description = "游戏标签，如'适老'、'接亲'、'儿童'") String tags) {

        Specification<Game> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (peopleCount != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("minPeople"), peopleCount));
                predicates.add(cb.greaterThanOrEqualTo(root.get("maxPeople"), peopleCount));
            }
            if (Boolean.TRUE.equals(hasElders)) {
                predicates.add(cb.isTrue(root.get("isSafe")));
                predicates.add(cb.like(root.get("tags"), "%适老%"));
            }
            if (tags != null && !tags.isBlank()) {
                predicates.add(cb.like(root.get("tags"), "%" + tags + "%"));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        return gameRepository.findAll(spec);
    }
}

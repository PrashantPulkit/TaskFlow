package com.taskflow.repository;

import com.taskflow.entity.BoardList;
import org.springframework.data.mongodb.repository.MongoRepository;


import java.util.List;

public interface BoardListRepository extends MongoRepository<BoardList, String> {


    List<BoardList> findByBoardIdOrderByPositionAsc(String boardId);

}

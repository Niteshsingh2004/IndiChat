package com.IndiChat.DTO;

import java.util.List;

import lombok.Data;

@Data
public class CheckContactsRequest {

    private List<String> phoneNumbers;
    
}


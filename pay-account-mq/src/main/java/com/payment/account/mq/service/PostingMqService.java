package com.payment.account.mq.service;

import com.payment.account.api.result.ApiResults.PostingResult;
import com.payment.account.mq.message.PostingCommandEnvelope;

public interface PostingMqService {

    PostingResult accept(PostingCommandEnvelope envelope);
}

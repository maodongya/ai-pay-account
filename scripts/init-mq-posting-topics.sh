#!/usr/bin/env bash
# 预创建 account-posting-command / account-posting-result Topic
set -euo pipefail

NAMESRV="${ROCKETMQ_NAMESRV:-127.0.0.1:9877}"
CLUSTER="${ROCKETMQ_CLUSTER:-DefaultCluster}"
QUEUE_COUNT="${ROCKETMQ_QUEUE_COUNT:-16}"

topics=(
  account-posting-command
  account-posting-result
)

for topic in "${topics[@]}"; do
  docker exec rmq-broker sh -c \
    "cd /home/rocketmq/rocketmq-4.9.6 && sh bin/mqadmin updateTopic -n rmq-namesrv:9876 -t $topic -c $CLUSTER -r $QUEUE_COUNT -w $QUEUE_COUNT" \
    && echo "created: $topic" \
    || echo "warn: $topic may already exist"
done

echo "NameServer: $NAMESRV"
echo "Topics ready for pay-account MQ posting (profile: mysql,mq)"

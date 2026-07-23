local rate = tonumber(ARGV[1])
local capacity = tonumber(ARGV[2])
local now = tonumber(ARGV[3])
local requested = tonumber(ARGV[4])

local values = redis.call('HMGET', KEYS[1], 'tokens', 'timestamp')
local tokens = tonumber(values[1])
local timestamp = tonumber(values[2])

if tokens == nil then
    tokens = capacity
    timestamp = now
end

local elapsed = math.max(0, now - timestamp)
local replenished = math.min(capacity, tokens + (elapsed * rate / 1000))
local allowed = 0

if replenished >= requested then
    replenished = replenished - requested
    allowed = 1
end

redis.call('HSET', KEYS[1], 'tokens', replenished, 'timestamp', now)
local fill_time_ms = math.ceil(capacity * 1000 / rate)
redis.call('PEXPIRE', KEYS[1], math.max(fill_time_ms * 2, 1000))

return allowed

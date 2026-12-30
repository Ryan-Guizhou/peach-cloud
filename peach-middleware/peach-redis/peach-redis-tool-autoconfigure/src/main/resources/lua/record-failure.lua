local key = KEYS[1]
local now = tonumber(ARGV[1])
local initialLockSec = tonumber(ARGV[2])
local lockThreshold = tonumber(ARGV[3])
local permanentThreshold = tonumber(ARGV[4])
local failCount = tonumber(redis.call('HGET', key, 'failCount') or '0') + 1
redis.call('HSET', key, 'failCount', failCount)
if failCount >= permanentThreshold then
  redis.call('HSET', key, 'permanent', '1')
  redis.call('HDEL', key, 'lockUntil')
  redis.call('PERSIST', key)
  return {failCount, -1, 1}
end
if failCount >= lockThreshold then
  local exponent = failCount - lockThreshold
  local lockSec = initialLockSec * (2 ^ exponent)
  local lockUntil = now + lockSec * 1000
  redis.call('HSET', key, 'lockUntil', lockUntil)
  redis.call('EXPIRE', key, lockSec + 86400)
  return {failCount, lockUntil, 0}
end
redis.call('EXPIRE', key, 86400)
return {failCount, 0, 0}

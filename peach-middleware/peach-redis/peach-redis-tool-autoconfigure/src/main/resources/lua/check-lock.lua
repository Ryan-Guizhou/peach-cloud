local permanent = redis.call('HGET', KEYS[1], 'permanent')
if permanent == '1' then
  local failCount = redis.call('HGET', KEYS[1], 'failCount') or '0'
  return {'LOCKED', 'PERMANENT', '0', failCount}
end
local lockUntil = tonumber(redis.call('HGET', KEYS[1], 'lockUntil') or '0')
local now = tonumber(ARGV[1])
if lockUntil > now then
  local failCount = redis.call('HGET', KEYS[1], 'failCount') or '0'
  return {'LOCKED', 'TEMPORARY', tostring(lockUntil), failCount}
end
return {'OK'}

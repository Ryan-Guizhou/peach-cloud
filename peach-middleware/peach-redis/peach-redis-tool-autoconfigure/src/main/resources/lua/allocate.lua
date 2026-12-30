local value = redis.call('GET', KEYS[1])
if not value or not string.match(value, '^%d+$') or #value > 18 then
    value = ARGV[1]
end
value = string.gsub(value, '^0+', '')
if value == '' then value = '0' end
local function less(a,b)
    return #a < #b or (#a == #b and a < b)
end
if less(value, ARGV[1]) then value = ARGV[1] end
if not less(value, ARGV[2]) then return '-1' end
redis.call('SET', KEYS[1], value)
redis.call('INCR', KEYS[1])
return redis.call('GET', KEYS[1])

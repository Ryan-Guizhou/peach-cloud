local old = redis.call('GET', KEYS[1])
if old then
    local ok, value = pcall(cjson.decode, old)
    if ok and type(value) == 'string' then
        ok, value = pcall(cjson.decode, value)
    end
    if ok and type(value) == 'table' and tonumber(value.revision) and tonumber(value.revision) > tonumber(ARGV[1]) then
        return 0
    end
end
redis.call('SET', KEYS[1], ARGV[2])
return 1

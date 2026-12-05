#!lua name=fencing

redis.register_function('fencing_acquire', function(keys, args)
    local lockKey = keys[1]
    local tokenKey = keys[2]
    local owner = args[1]
    local ttl = tonumber(args[2])

    if redis.call('exists', lockKey) == 0 then
        local token = redis.call('incr', tokenKey)
        redis.call('psetex', lockKey, ttl, owner)
        return {1, token}
    end

    return {0, 0}
end)

redis.register_function('fencing_release', function(keys, args)
    local lockKey = keys[1]
    local owner = args[1]

    if redis.call('get', lockKey) == owner then
        redis.call('del', lockKey)
        return 1
    end

    return 0
end)

redis.register_function('fencing_renew', function(keys, args)
    local lockKey = keys[1]
    local owner = args[1]
    local ttl = tonumber(args[2])

    if redis.call('get', lockKey) == owner then
        redis.call('pexpire', lockKey, ttl)
        return 1
    end

    return 0
end)

redis.register_function('fencing_is_held', function(keys, args)
    return redis.call('get', keys[1]) == args[1] and 1 or 0
end)
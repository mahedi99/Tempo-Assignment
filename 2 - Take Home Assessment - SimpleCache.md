## Code Review

You are reviewing the following code submitted as part of a task to implement an item cache in a highly concurrent application. The anticipated load includes: thousands of reads per second, hundreds of writes per second, tens of concurrent threads.
Your objective is to identify and explain the issues in the implementation that must be addressed before deploying the code to production. Please provide a clear explanation of each issue and its potential impact on production behaviour.

```kotlin
import java.util.concurrent.ConcurrentHashMap

class SimpleCache<K, V> {
    private val cache = ConcurrentHashMap<K, CacheEntry<V>>()
    private val ttlMs = 60000 // 1 minute
    
    data class CacheEntry<V>(val value: V, val timestamp: Long)
    
    fun put(key: K, value: V) {
        cache[key] = CacheEntry(value, System.currentTimeMillis())
    }
    
    fun get(key: K): V? {
        val entry = cache[key]
        if (entry != null) {
            if (System.currentTimeMillis() - entry.timestamp < ttlMs) {
                return entry.value
            }
        }
        return null
    }
    
    fun size(): Int {
        return cache.size
    }
}
```

## Review
There are a few issues that I can notice in the implementation:
1. Memory leak: as we are not considering to remove the expired items, cache can grow indefinitely which could cause memory a leak.
2. get() function doesn't differentiate between a missing item and an expired item. We need to return an explicit reason for a null value.
3. ttlMs: as it is hardcoded, is  constant for all, we may need it to be configurable to make it flexible for different items with different TTL.
4. Concurrency issue: even though concurrent guarantees thread-safety, the code get() function uses is not atomic, which could leave a small window for a race condition to return an old object.
   explanation: let's consider an example
   Thread-1 calls get() on an object, at the same time Thread-2 calls put(). As Thread-1 reads before Thread-2 writes, by the time Thread-1 finishes computation returns the old object, Thread-2 may have updated the object.
5. It would be preferable to store the computed expiry timestamp. This way we will require less computation on get(). Eg: `cache[key] = CacheEntry(value, System.currentTimeMillis() + ttlMs)`
6. `System.currentTimeMillis()` could be bad for reliability. It could go backwards for any system clock inconstancy, thus the cache object could expire later than expected. It is preferable to use `System.nanoTime()` for reliability.
7. In a highly concurrent environment `cache.size()` could take more than O(1) as it may require acquiring a lock on the entire map.
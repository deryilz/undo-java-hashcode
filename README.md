# About

Each String in Java has a method `.hashCode()` which converts it to an int. This is used in Minecraft to convert seeds entered as text into actual numeric seeds. Anyway, the point of this repo is just to understand how this process works and find a cool way to reverse it.

The formula for calculating the hash code looks like this: (psuedocode idk)

```java
int hashCode(String str) {
    int hash = 0;
    for (char c : str) {
        hash *= 31;
        hash += c;
    }
    return hash;
}
```

Of course, there is lots of overflow going on here for longer strings. But that doesn't matter since we will do all math mod 2^32, and multiplication/addition behaves nicely whether you're working with signed numbers or not.

First, let's rewrite this as a more mathy formula, each time multiplying the whole thing by 31 and adding a character:

```
hash(str) = 31(31(31(str[0]) + str[1]) + str[2]) + str[3]
```

Expanding this, you get:

```
hash(str) = 31^3 * str[0] + 31^2 * str[1] + 31 * str[2] + str[3]
```

More generally, where `n` is the length of the string:

```
hash(str) = 31^(n-1) * str[0] + 31^(n-2) * str[1] + ... + 31^0 * str[n-1]
```

So how can we undo this and find strings where the hash is a certain value, say 0?

First of all, let's say we restrict the strings to be lowercase alphabetical characters (26 options), and choose a maximum `n` of 8. That's what I do in my own code.

Trying all 26^8 strings would take too long! That number is roughly 209 billion which is a bit too many.

To make things easier, let's try to split up the problem and see what happens to the hash when we concatenate two strings together. Let's keep n as the length of the start string, and set m to be the size of the end one:

```
hash(start + end) =
    31^(m+n-1) * start[0] + 31^(m+n-2) * start[1] + ... + 31^m * start[n-1]
    + 31^(m-1) * end[0] + 31^(m-2) * end[1] + ... + 31^0 * start[m-1]
```

You may notice that we can replace the third line with `hash(end)`:

```
hash(start + end) =
    31^(m+n-1) * start[0] + 31^(m+n-2) * start[1] + ... + 31^m * start[n-1]
    + hash(end)
```

But the second line also looks a lot like `hash(start)`. However, instead of the exponents going (n-1, n-2, ..., 0), they go (m+n-1, m+n-2, ... m). In other words, all the exponents have been increased by `m`, which means the whole expression has been multiplied by 31^m. So:

```
hash(start + end) =
    31^m * hash(start)
    + hash(end)
```

This is a pretty cool result! Remember our goal: we are solving for a certain `hash(start + end)`. So we'll rename that to `H`, the hash we are solving for.

Here's a cleaner version of the equation so we don't need to remember what m is:

```
H = 31^len(end) * hash(start) + hash(end)
```

Now our goal is to separate `start` and `end` onto different sides of the equation.

```
H = 31^len(end) * hash(start) + hash(end)

H - hash(end) = 31^len(end) * hash(start)

(H - hash(end)) / 31^len(end) = hash(start)
```

So, if we have an ending half of our mystery string, we can easily find what the hash of the starting half would have to be. Then `start + end` will have a hash of `H`. That's pretty cool!

But wait, division? Won't that be an issue in Java, where `3 / 2` is 1? Integer division seems like it would mess things up here. Not quite! You can solve this with a really cool math trick: modular inverses. There is a really general rule about these, but for int math all you need to know is this:

> For every odd int `a`, there is exactly one other int `b` where `a * b = 1`

Which means, of course, `b = 1 / a` (in math, not Java). Therefore we call `b` the inverse of `a`. Multiplying any Java int by `a` then `b` will just take you back to the starting number, since `x * a * b = x * (a * b) = x * 1`. In other words, multiplying by `b` is the exact same as dividing by `a`.

For our integer 31, the corresponding integer is -1108378657. Why?

Well, first of all, signed form is weird. As an unsigned (positive) number, -1108378657 is really 3186588639, which is how it's actually represented in bits. Then:

3186588639 * 31 = 98784247809

98784247809 % 2^32 = 1

So, in int math, multiplying these two numbers would overflow a bunch of times over the 2^32 boundary before finally resulting in a 1.

Let's rename this special number -1108378657 to I, so we don't have to remember it. Remember, I is the inverse of 31. So multiplying by I^len(end) is the same as dividing by 31^len(end). Therefore we can substitute that into our equation to get something more Java-friendly:

```
(H - hash(end)) / 31^len(end) = hash(start)

(H - hash(end)) * I^len(end) = hash(start)
```

Now we can put this together. Remember how earlier we said we'd have to search 26^8 strings, which is roughly 209 billion. Let's try a new approach called meet-in-the-middle.

We generate all strings up to length 4. (Yes, only half of 8, because this is the max length of our `end` and `start` strings.) Then we put these all into a HashMap, using `map.put(string.hashCode(), string)`. In other words, we can easily search for a string of length 4 if we know its hash code. This map doesn't take very much time to generate, since the number of entries in this case is only around `26^4 + 26^3 + ... + 26^0`, or 475 thousand.

Now that all the half-strings are in a map, we can use the formula to find working pairs.
- We go through each entry of `(hash, string)` in the map.
- We treat the string as a potential `end` to our mystery string, and figure out what the hash of the `start` would have to be. We can use our formula, `(H - hash(end)) * I^len(end)`, for this. Of course, we precompute possible powers of I before running this loop at all.
- We find the string in the map that has this hash, which is an `O(1)` operation. 
- Normally it's `null`, which means there can't be a solution ending with our `end`. However, if there is some kind of result (`start`), we have found a working string! `hash(start + end) = H` from our math.

So we went through 475k things to make the map, and another 475k to search through it and find pairs. Therefore we have decreased the runtime from 209 billion iterations to under a million. It should now take roughly 0.00004% of the time it used to.

For fun, we can run our program on the hash 0 and get cool results like:
- `"zsjpxah"`
- `"elevflik"`
- `"rounibuf"`
- And of course, `""`

Note: `(26^8 + 26^7 + ... + 26^0) / 2^32` is roughly 50, so that's how many string results you'd expect to see per seed. 

# Extra modifications

In my code, I store all the possible strings for each hash, not just one. Otherwise, in theory, two starts or ends might have the same hash and one would overwrite the other, which means could you miss out on some possible strings. I think this is pretty rare though.

Also, feel free to change the length from 8 to 10 or 12. Of course, it gets slower (and uses much more memory!) as you do this, but this approach to calculating strings should still be one of the most efficient. Also, feel free to change the code to use uppercase characters, or anything else!

Thanks for reading!

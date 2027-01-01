package com.loudsight.introspection.serialization;

import com.loudsight.introspection.serialization.transform.StringIntrospectedTransform;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

import com.loudsight.useful.helper.ClassHelper;
import com.loudsight.useful.helper.logging.LoggingHelper;
import org.agrona.DirectBuffer;
import org.jspecify.annotations.Nullable;

/**
 * Abstract base class for entity serialization and deserialization.
 * @param <T> the entity type
 */
public abstract class IntrospectedTransform<T> {
    private static final LoggingHelper logger = LoggingHelper.wrap(LoggingHelper.class);

    /**
     * The entity type associated with this transform.
     */
    protected final IntrospectedType entityType;
    /**
     * The target classes this transform can handle.
     */
    private final List<Class<?>> targetClass;

    /**
     * Constructs an IntrospectedTransform with the specified entity type and target classes.
     * @param entityType the entity type
     * @param targetClass the target classes
     */
    public IntrospectedTransform(IntrospectedType entityType, Class<?>... targetClass) {
        this.entityType = entityType;
        this.targetClass = List.of(targetClass);
    }

    /**
     * Gets the target classes.
     * @return list of target classes
     */
    public List<Class<?>> getTargetClass() {
        return targetClass;
    }

    /**
     * Checks if this transform can handle the given entity.
     * @param entity the entity to check
     * @return true if this transform can handle the entity
     */
    public boolean canTransform(Object entity) {
        return targetClass.stream().anyMatch(it -> it.isAssignableFrom(entity.getClass()));
    }

    /**
     * Serializes the entity to a list of bytes.
     * @param entity the entity to serialize
     * @param bytes the list to write bytes to
     */
    public abstract void serializeValue(T entity, List<Byte> bytes);

    /**
     * Deserializes an entity from an iterator of bytes.
     * @param bytes the iterator of bytes
     * @return the deserialized entity
     */
    public abstract T deserializeValue(Iterator<Byte> bytes);

    /**
     * Writes a string to the byte list.
     * @param str the string to write
     * @param bytes the byte list
     */
    protected void writeStr(String str, List<Byte> bytes) {
        // The length is the number of bytes that follow, not characters: they differ for anything outside ASCII,
        // and a reader that trusts the length would otherwise stop short and read the rest as the next field.
        var utf8 = str.getBytes(StandardCharsets.UTF_8);
        writeInt(utf8.length, bytes);
        for (var b : utf8) {
            bytes.add(b);
        }
    }

    /**
     * Writes a long to the byte list.
     * @param value the long value to write
     * @param bytes the byte list
     */
    protected void writeLong(long value, List<Byte> bytes) {
        var acc = value;
        for (int i = 0; i < 8; i++) {
            bytes.add(Long.valueOf(acc & 0xFF).byteValue());
            acc = acc >> 8;
        }
    }

    /**
     * Reads a long from the byte iterator.
     * @param bytes the byte iterator
     * @return the long value
     */
    protected long readLong(Iterator<Byte> bytes) {
        var value = 0L;
        for (int i = 0; i < 8; i++) {
            // The cast is load-bearing: without it the & 0xff promotes only to int, and the
            // i = 4..7 iterations would shift an int by 32..56 bits, which Java evaluates modulo
            // 32 and silently wraps. Long.valueOf() used to supply the width; (long) now does.
            value += ((long) (bytes.next() & 0xff)) << (i * 8);
        }

        return value;
    }

    /**
     * Writes an integer to the byte list.
     * @param length the integer value to write
     * @param bytes the byte list
     */
    protected void writeInt(int length, List<Byte> bytes) {
        for (int i = 0; i < 4; i++) {
            bytes.add(Integer.valueOf((length >> (i * 8)) & 0xFF).byteValue());
        }
    }

    /**
     * Reads an integer from the byte iterator.
     * @param bytes the byte iterator
     * @return the integer value
     */
    protected int readInt(Iterator<Byte> bytes) {
        var length = 0;
        for (int i  = 0; i  < 4; i ++) {
            length += ((bytes.next() & 0xff) << (i * 8));
        }
        return length;
    }


//    companion object {
        /**
         * Reads a string from the byte iterator.
         * @param bytes the byte iterator
         * @return the deserialized string
         */
        public static String  readStr(Iterator<Byte> bytes) {
            var length = StringIntrospectedTransform.getInstance().readInt(bytes);
            if (length < 0 || length > 100000) {
                // Capture and log the issue with full context
                var ex = new IllegalStateException("readStr: invalid length=" + length + " (0x" + Integer.toHexString(length) + ")");
                logger.logError("[IntrospectedTransform] {}", ex.getMessage(), ex);
                throw ex;
            }
            var outBytes = new ArrayList<Byte>();
            for (int i  = 0; i  < length; i ++) {
                if (!bytes.hasNext()) {
                    logger.logError("[IntrospectedTransform] readStr: iterator exhausted at i=" + i + ", expected length=" + length);
                }
                outBytes.add(bytes.next());
            }
            // todo fixme
            var primitiveBytes = new byte[outBytes.size()];

            for (int i  = 0; i  < length; i ++) {
                primitiveBytes[i] = outBytes.get(i);
            }

            return new String(primitiveBytes, StandardCharsets.UTF_8);
        }
        /**
         * Serializes an entity to a byte array.
         * @param entity the entity to serialize
         * @return the byte array
         */
        public static <T> byte[] serialize(T entity) {
            var outBytes = new ArrayList<Byte>();
            serialize(entity, outBytes);

            var primitiveBytes = new byte[outBytes.size()];

            for (int i  = 0; i  < primitiveBytes.length; i ++) {
                primitiveBytes[i] = outBytes.get(i);
            }

            return primitiveBytes;
        }

        /**
         * Serializes an entity to a list of bytes.
         * @param entity the entity to serialize
         * @param bytes the byte list
         */
        public static <T> void serialize(@Nullable T entity, List<Byte> bytes) {
            if (entity == null) {
                bytes.add(IntrospectedType.NULL.getCode());
                return;
            }
            IntrospectedTransform<T> entityTransform =  IntrospectedTransforms.getInstance().getTransform(entity);

            if (entityTransform != null) {
                entityTransform.serializeValue(entity, bytes);
            } else {
                throw new IllegalStateException("No transformer found for " + entity.getClass());
            }
        }

        // The <T> T shape on the four deserialize overloads below is this serializer's call
        // convention - the caller's assignment target picks the type - so the type parameter
        // deliberately appears only in the return type.
        /**
         * Deserializes an entity from a byte array.
         * @param bytes the byte array
         * @return the deserialized entity
         */
        @SuppressWarnings("TypeParameterUnusedInFormals")
        public static <T> T deserialize(byte[] bytes) {
            return deserialize(bytes, 0, bytes.length);
        }

        /**
         * Deserializes an entity from a DirectBuffer.
         * @param buffer the DirectBuffer containing data
         * @param offset the offset in bytes
         * @param length the length in bytes
         * @return the deserialized entity
         */
        @SuppressWarnings("TypeParameterUnusedInFormals")
        public static <T> T deserialize(DirectBuffer buffer, int offset, int length) {
            var byteIterator = new Iterator<Byte>() {
                int index = offset;
                final int endIndex = offset + length;

                @Override
                public boolean hasNext() {
                    return index < endIndex;
                }

                @Override
                public Byte next() {
                    if (index >= endIndex || index >= buffer.capacity()) {
                        logger.logError("DirectBuffer iterator error: index=" + index + ", endIndex=" + endIndex + ", capacity=" + buffer.capacity());
                        throw new NoSuchElementException();
                    }
                    var res = buffer.getByte(index);
                    index++;
                    return res;
                }

                @Override
                public String toString() {
                    return "Iterator[pos=" + (index - offset) + "/" + length + "]";
                }
            };

            return deserialize(byteIterator);
        }

        /**
         * Deserializes an entity from a byte array with offset and length.
         * @param bytes the byte array
         * @param offset the offset
         * @param length the length
         * @return the deserialized entity
         */
        @SuppressWarnings("TypeParameterUnusedInFormals")
        public static <T> T deserialize(byte[] bytes, int offset, int length) {
            var byteIterator = new Iterator<Byte>() {
                int index = offset;

                @Override
                public boolean hasNext() {
                    return index < length;
                }

                @Override
                public Byte next() {
                    if (index >= length) {
                        throw new NoSuchElementException();
                    }
                    var res = bytes[index];
                    index++;
                    return res;
                }
            };

            return deserialize(byteIterator);
        }

    /**
     * Deserializes an entity from a byte iterator.
     * @param bytes the byte iterator
     * @return the deserialized entity
     */
    @SuppressWarnings("TypeParameterUnusedInFormals")
    public static <T> T deserialize(Iterator<Byte> bytes) {
            var entityType = IntrospectedType.getIntrospectedType(bytes.next());
            var entityTransform = IntrospectedTransforms.getInstance().getTransform(entityType);

            return ClassHelper.uncheckedCast(entityTransform.deserializeValue(bytes));
        }
    
    /**
     * Deserializes an entity from a byte iterator with fragment support.
     * This method can handle partial data and will return INCOMPLETE if more data is needed.
     * @param bytes the byte iterator
     * @return the fragment result
     */
    public static <T> FragmentResult<T> deserializeFragment(Iterator<Byte> bytes) {
        // Create a counting iterator to track bytes consumed
        var countingIterator = new CountingIterator(bytes);
        
        try {
            // Read entity type code (1 byte)
            if (!countingIterator.hasNext()) {
                return FragmentResult.incomplete(0);
            }
            byte entityTypeByte = countingIterator.next();
            
            var entityType = IntrospectedType.getIntrospectedType(entityTypeByte);
            var entityTransform = IntrospectedTransforms.getInstance().getTransform(entityType);
            
            // Try to deserialize the entity
            T entity = ClassHelper.uncheckedCast(entityTransform.deserializeValue(countingIterator));
            
            return FragmentResult.success(entity, countingIterator.getCount());
            
        } catch (NoSuchElementException e) {
            // Ran out of data during deserialization
            return FragmentResult.incomplete(countingIterator.getCount());
        } catch (Exception e) {
            // Invalid data
            return FragmentResult.invalid(countingIterator.getCount());
        }
    }
    
    /**
     * Iterator wrapper that counts how many bytes have been consumed.
     */
    private static class CountingIterator implements Iterator<Byte> {
        private final Iterator<Byte> delegate;
        private int count;
        
        CountingIterator(Iterator<Byte> delegate) {
            this.delegate = delegate;
        }
        
        @Override
        public boolean hasNext() {
            return delegate.hasNext();
        }
        
        @Override
        public Byte next() {
            if (!delegate.hasNext()) {
                throw new NoSuchElementException();
            }
            Byte b = delegate.next();
            count++;
            return b;
        }
        
        int getCount() {
            return count;
        }
    }
//    }
}
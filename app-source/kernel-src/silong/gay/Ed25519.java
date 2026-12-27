package silong.gay;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * 精简 Ed25519 验签实现（只做 verify，不依赖 Android 版本 / BouncyCastle）。
 * 内核只保存公钥；私钥在 GitHub Secrets，绝不进入 APK 或仓库。
 */
public final class Ed25519 {
    private static final BigInteger P = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19));
    private static final BigInteger L = BigInteger.ONE.shiftLeft(252)
            .add(new BigInteger("27742317777372353535851937790883648493"));
    private static final BigInteger D = BigInteger.valueOf(-121665)
            .multiply(BigInteger.valueOf(121666).modInverse(P)).mod(P);
    private static final BigInteger I = BigInteger.TWO.modPow(P.subtract(BigInteger.ONE).shiftRight(2), P);
    private static final BigInteger TWO_D = D.shiftLeft(1).mod(P);
    private static final byte[] BASE_ENC = {
            0x58, 0x66, 0x66, 0x66, 0x66, 0x66, 0x66, 0x66,
            0x66, 0x66, 0x66, 0x66, 0x66, 0x66, 0x66, 0x66,
            0x66, 0x66, 0x66, 0x66, 0x66, 0x66, 0x66, 0x66,
            0x66, 0x66, 0x66, 0x66, 0x66, 0x66, 0x66, 0x66
    };
    private static final Point BASE = decompress(BASE_ENC);

    private Ed25519() {}

    public static boolean verify(byte[] pubKey, byte[] message, byte[] signature) {
        try {
            if (pubKey == null || message == null || signature == null
                    || pubKey.length != 32 || signature.length != 64) return false;
            byte[] rBytes = Arrays.copyOfRange(signature, 0, 32);
            byte[] sBytes = Arrays.copyOfRange(signature, 32, 64);
            BigInteger s = littleEndian(sBytes);
            if (s.compareTo(L) >= 0) return false;
            Point a = decompress(pubKey);
            Point r = decompress(rBytes);
            if (a == null || r == null) return false;
            MessageDigest md = MessageDigest.getInstance("SHA-512");
            md.update(rBytes);
            md.update(pubKey);
            md.update(message);
            BigInteger k = littleEndian(md.digest()).mod(L);
            Point lhs = scalarMult(BASE, s);
            Point rhs = add(r, scalarMult(a, k));
            return Arrays.equals(encode(lhs), encode(rhs));
        } catch (Throwable t) {
            return false;
        }
    }

    private static BigInteger littleEndian(byte[] b) {
        byte[] r = new byte[b.length];
        for (int i = 0; i < b.length; i++) r[i] = b[b.length - 1 - i];
        return new BigInteger(1, r);
    }

    private static byte[] encode(Point p) {
        BigInteger z = p.z.modInverse(P);
        BigInteger x = p.x.multiply(z).mod(P);
        BigInteger y = p.y.multiply(z).mod(P);
        byte[] out = new byte[32];
        for (int i = 0; i < 32; i++) {
            out[i] = (byte) y.shiftRight(8 * i).intValue();
        }
        if (x.testBit(0)) out[31] |= (byte) 0x80;
        return out;
    }

    private static Point decompress(byte[] enc) {
        if (enc == null || enc.length != 32) return null;
        byte[] tmp = enc.clone();
        int sign = (tmp[31] >>> 7) & 1;
        tmp[31] &= 0x7f;
        BigInteger y = littleEndian(tmp);
        if (y.compareTo(P) >= 0) return null;
        BigInteger y2 = y.multiply(y).mod(P);
        BigInteger u = y2.subtract(BigInteger.ONE).mod(P);
        BigInteger v = D.multiply(y2).add(BigInteger.ONE).mod(P);
        BigInteger v3 = v.modPow(BigInteger.valueOf(3), P);
        BigInteger v7 = v3.multiply(v3).multiply(v).mod(P);
        BigInteger x = u.multiply(v3).multiply(u.multiply(v7).mod(P).modPow(P.subtract(BigInteger.valueOf(5)).shiftRight(3), P)).mod(P);
        BigInteger vx2 = v.multiply(x).multiply(x).mod(P);
        if (!vx2.equals(u)) {
            if (vx2.negate().mod(P).equals(u)) x = x.multiply(I).mod(P);
            else return null;
        }
        if (x.testBit(0) != (sign == 1)) x = x.negate().mod(P);
        if (x.signum() == 0 && sign == 1) return null;
        return new Point(x, y, BigInteger.ONE, x.multiply(y).mod(P));
    }

    private static Point add(Point p, Point q) {
        BigInteger a = p.y.subtract(p.x).multiply(q.y.subtract(q.x)).mod(P);
        BigInteger b = p.y.add(p.x).multiply(q.y.add(q.x)).mod(P);
        BigInteger c = TWO_D.multiply(p.t).multiply(q.t).mod(P);
        BigInteger d = p.z.shiftLeft(1).multiply(q.z).mod(P);
        BigInteger e = b.subtract(a);
        BigInteger f = d.subtract(c);
        BigInteger g = d.add(c);
        BigInteger h = b.add(a);
        return new Point(e.multiply(f).mod(P), g.multiply(h).mod(P),
                f.multiply(g).mod(P), e.multiply(h).mod(P));
    }

    private static Point dbl(Point p) {
        BigInteger a = p.x.multiply(p.x).mod(P);
        BigInteger b = p.y.multiply(p.y).mod(P);
        BigInteger c = p.z.multiply(p.z).shiftLeft(1).mod(P);
        BigInteger d = a.negate().mod(P);
        BigInteger e = p.x.add(p.y).pow(2).subtract(a).subtract(b).mod(P);
        BigInteger g = d.add(b);
        BigInteger f = g.subtract(c);
        BigInteger h = d.subtract(b);
        return new Point(e.multiply(f).mod(P), g.multiply(h).mod(P),
                f.multiply(g).mod(P), e.multiply(h).mod(P));
    }

    private static Point scalarMult(Point p, BigInteger k) {
        Point r = new Point(BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE, BigInteger.ZERO);
        Point b = p;
        while (k.signum() > 0) {
            if (k.testBit(0)) r = add(r, b);
            b = dbl(b);
            k = k.shiftRight(1);
        }
        return r;
    }

    private static final class Point {
        final BigInteger x, y, z, t;
        Point(BigInteger x, BigInteger y, BigInteger z, BigInteger t) {
            this.x = x; this.y = y; this.z = z; this.t = t;
        }
    }
}
package org.example;

import org.arc.Arc;

public class ArcNamedPoolExample {
    public static void main(String[] args) {
        Arc.ArcPool<MutableMarketData> pool = Arc.ArcPool.getOrCreateNamedPool("market-data-pool",
                MutableMarketData::new, 8);

        // Register a consumer before creating objects so new Arcs inherit the consumer mask
        Arc.ConsumerToken<MutableMarketData> token = pool.registerConsumer();

        try (Arc<MutableMarketData> arc = pool.acquire()) {
            MutableMarketData.MutableBuilder b = arc.get().asMutable();
            b.clear()
             .setSecurityId(12345L)
             .setBid(101.5)
             .setAsk(102.25);

            System.out.println("SecurityId=" + arc.get().getSecurityId() +
                    " bid=" + arc.get().getBid() + " ask=" + arc.get().getAsk());

            // Copy the reference to simulate multiple consumers
            arc.copy();
            // Verify access using the token
            token.checkAccess(arc);
        }

        System.out.println("Pool size after return = " + pool.getPoolSize());
    }

    public interface MarketData {
        long getSecurityId();

        double getBid();

        double getAsk();

        interface Builder {
            Builder setSecurityId(long securityId);

            Builder setBid(double bid);

            Builder setAsk(double ask);

            Builder clear();

            MarketData build();
        }
    }

    public static class MutableMarketData implements MarketData {
        private final MutableBuilder mutableBuilder = new MutableBuilder(this);
        private long securityId;
        private double bid;
        private double ask;

        private void clear() {
            securityId = 0;
            bid = Double.NaN;
            ask = Double.NaN;
        }

        @Override
        public long getSecurityId() {
            return securityId;
        }

        @Override
        public double getBid() {
            return bid;
        }

        @Override
        public double getAsk() {
            return ask;
        }

        public MutableBuilder asMutable() {
            return mutableBuilder;
        }

        public static class MutableBuilder implements MarketData.Builder {
            private final MutableMarketData v;

            private MutableBuilder(MutableMarketData v) {
                this.v = v;
            }

            @Override
            public Builder setSecurityId(long securityId) {
                v.securityId = securityId;
                return this;
            }

            @Override
            public Builder setBid(double bid) {
                v.bid = bid;
                return this;
            }

            @Override
            public Builder setAsk(double ask) {
                v.ask = ask;
                return this;
            }

            @Override
            public Builder clear(){
                v.clear();
                return this;
            }

            @Override
            public MarketData build() {
                return v;
            }
        }
    }
}

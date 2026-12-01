package com.halftonestudio;

/** Exact bounded search over eight physical chips with the foundation fixed. */
final class OpaqueActiveSwatchSelector {
    private OpaqueActiveSwatchSelector() {}

    static double loss(double[] a, double[] b) {
        double l=a[0]-b[0], x=a[1]-b[1], y=a[2]-b[2];
        return 1.45*l*l+x*x+y*y;
    }

    static int[] select(double[][] samples, double[][] chips, int foundation, int count) {
        final int n=samples.length;
        final double[][] costs=new double[n][8];
        final int[] group=new int[n], population=new int[8];
        for(int j=0;j<n;j++) {
            int best=0;
            for(int i=0;i<8;i++) {
                costs[j][i]=loss(samples[j],chips[i]);
                if(costs[j][i]<costs[j][best])best=i;
            }
            group[j]=best; population[best]++;
        }
        // Bounded importance boost for minority colors: never more than 3x.
        // Nearest-chip groups keep both light/dark and chromatic accents in play.
        final double[] weight=new double[n];
        for(int j=0;j<n;j++)weight[j]=Math.min(3,Math.sqrt((double)n/population[group[j]]));
        int anchor=1<<foundation, chosen=0;
        double bestLoss=Double.POSITIVE_INFINITY, bestSpread=-1;
        for(int mask=1;mask<256;mask++) {
            if((mask&anchor)==0||Integer.bitCount(mask)!=count)continue;
            double total=0;
            for(int j=0;j<n;j++) {
                double min=costs[j][foundation];
                for(int i=0;i<8;i++)if((mask&(1<<i))!=0)min=Math.min(min,costs[j][i]);
                total+=weight[j]*min;
            }
            double spread=0;
            for(int i=0;i<8;i++)if((mask&(1<<i))!=0)
                for(int k=i+1;k<8;k++)if((mask&(1<<k))!=0)spread+=loss(chips[i],chips[k]);
            if(total<bestLoss-1e-12||(Math.abs(total-bestLoss)<=1e-12&&spread>bestSpread+1e-12)) {
                bestLoss=total; bestSpread=spread; chosen=mask;
            }
        }
        // Retain marginal-improvement ordering among the chosen overlay chips.
        // This is a preset decision only, not a reorder of an existing project.
        int[] order=new int[8]; order[0]=foundation;
        int used=anchor;
        double[] remaining=new double[n];
        for(int j=0;j<n;j++)remaining[j]=costs[j][foundation];
        for(int slot=1;slot<count;slot++) {
            int best=-1; double gain=-1, separation=-1;
            for(int i=0;i<8;i++)if((chosen&(1<<i))!=0&&(used&(1<<i))==0) {
                double improvement=0, distance=Double.POSITIVE_INFINITY;
                for(int j=0;j<n;j++)improvement+=weight[j]*Math.max(0,remaining[j]-costs[j][i]);
                for(int k=0;k<slot;k++)distance=Math.min(distance,loss(chips[i],chips[order[k]]));
                if(improvement>gain+1e-12||(Math.abs(improvement-gain)<=1e-12&&distance>separation+1e-12)) {
                    best=i; gain=improvement; separation=distance;
                }
            }
            order[slot]=best; used|=1<<best;
            for(int j=0;j<n;j++)remaining[j]=Math.min(remaining[j],costs[j][best]);
        }
        int slot=count;
        for(int i=0;i<8;i++)if((used&(1<<i))==0)order[slot++]=i;
        return order;
    }
}

package com.securelawyercloud.ai;
import java.net.http.HttpResponse;
import java.nio.ByteBuffer;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.Flow;
import java.io.IOException;
/** Java 21 subscriber with a hard response byte limit. */
final class LimitedBodySubscriber implements HttpResponse.BodySubscriber<byte[]> {
 private final HttpResponse.BodySubscriber<byte[]> delegate=HttpResponse.BodySubscribers.ofByteArray();
 private Flow.Subscription subscription;private int total;private boolean stopped;
 public CompletionStage<byte[]> getBody(){return delegate.getBody();}
 public void onSubscribe(Flow.Subscription subscription){this.subscription=subscription;delegate.onSubscribe(subscription);}
 public void onNext(List<ByteBuffer> chunks){if(stopped)return;for(var chunk:chunks){total+=chunk.remaining();if(total>150000){stopped=true;subscription.cancel();delegate.onError(new IOException("AI response limit exceeded"));return;}}delegate.onNext(chunks);}
 public void onError(Throwable error){if(!stopped){stopped=true;delegate.onError(error);}}
 public void onComplete(){if(!stopped){stopped=true;delegate.onComplete();}}
}

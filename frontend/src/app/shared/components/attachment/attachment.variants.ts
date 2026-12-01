import { cva, type VariantProps } from 'class-variance-authority';

// Structure lives here, the look in the `cn-*` markers (style sheets), the same split as shadcn/ui's attachment.

export const attachmentVariants = cva(
  'rounded-xl w-fit focus-within:ring-1 focus-within:ring-ring/50 group/attachment relative flex max-w-full min-w-0 shrink-0 flex-wrap border bg-card text-card-foreground transition-colors has-[>a,>button]:hover:bg-muted/50 data-[state=error]:border-destructive/30 data-[state=idle]:border-dashed',
  {
    variants: {
      zState: {
        idle: '',
        uploading: '',
        processing: '',
        error: '',
        done: '',
      },
      zSize: {
        default: 'gap-2 text-sm has-data-[slot=attachment-content]:px-2.5 has-data-[slot=attachment-content]:py-2 has-data-[slot=attachment-media]:p-2',
        sm: 'gap-2.5 text-xs has-data-[slot=attachment-content]:px-2 has-data-[slot=attachment-content]:py-1.5 has-data-[slot=attachment-media]:p-1.5',
        xs: 'gap-1.5 text-xs rounded-lg has-data-[slot=attachment-content]:px-1.5 has-data-[slot=attachment-content]:py-1 has-data-[slot=attachment-media]:p-1',
      },
      zOrientation: {
        horizontal: 'min-w-40 items-center',
        vertical: 'w-24 has-data-[slot=attachment-content]:w-30 flex-col',
      },
    },
    defaultVariants: { zState: 'done', zSize: 'default', zOrientation: 'horizontal' },
  },
);

export const attachmentMediaVariants = cva(
  "bg-muted text-foreground w-10 rounded-lg [--ng-icon__size:1rem] group-data-[size=sm]/attachment:w-8 group-data-[size=xs]/attachment:w-7 group-data-[size=xs]/attachment:rounded-md [&_svg:not([class*='size-'])]:size-4 group-data-[size=xs]/attachment:[&_svg:not([class*='size-'])]:size-3.5 group-data-[orientation=vertical]/attachment:w-full group-data-[orientation=vertical]/attachment:[&_svg:not([class*='size-'])]:size-6 group-data-[orientation=vertical]/attachment:*:data-[slot=spinner]:size-6! group-data-[size=xs]/attachment:[--ng-icon__size:0.875rem] group-data-[orientation=vertical]/attachment:[--ng-icon__size:1.5rem] relative flex aspect-square shrink-0 items-center justify-center overflow-hidden group-data-[state=error]/attachment:bg-destructive/10 group-data-[state=error]/attachment:text-destructive [&_svg]:pointer-events-none",
  {
    variants: {
      zVariant: {
        icon: '',
        image: 'opacity-60 group-data-[state=idle]/attachment:opacity-100 group-data-[state=done]/attachment:opacity-100 *:[img]:aspect-square *:[img]:w-full *:[img]:object-cover',
      },
    },
    defaultVariants: { zVariant: 'icon' },
  },
);

export const attachmentContentVariants = cva('leading-tight group-data-[orientation=vertical]/attachment:px-1 max-w-full min-w-0 flex-1');
export const attachmentTitleVariants = cva(
  'font-medium block max-w-full min-w-0 truncate group-data-[state=processing]/attachment:shimmer group-data-[state=uploading]/attachment:shimmer',
);
export const attachmentDescriptionVariants = cva(
  'mt-0.5 text-xs block max-w-full min-w-0 truncate text-muted-foreground group-data-[state=error]/attachment:text-destructive/80',
);
export const attachmentActionsVariants = cva('relative z-20 group-data-[orientation=vertical]/attachment:absolute group-data-[orientation=vertical]/attachment:top-3 group-data-[orientation=vertical]/attachment:end-3 group-data-[orientation=vertical]/attachment:gap-1 flex shrink-0 items-center');
export const attachmentActionVariants = cva('');
export const attachmentTriggerVariants = cva('absolute inset-0 z-10 outline-none absolute inset-0 z-10 outline-none');
export const attachmentGroupVariants = cva(
  'gap-3 scroll-px-1 py-1 flex min-w-0 scroll-fade-x snap-x snap-mandatory scrollbar-none overflow-x-auto overscroll-x-contain outline-none focus-visible:ring-2 focus-visible:ring-ring *:data-[slot=attachment]:flex-none *:data-[slot=attachment]:snap-start',
);

export type ZardAttachmentStateVariants = NonNullable<VariantProps<typeof attachmentVariants>['zState']>;
export type ZardAttachmentSizeVariants = NonNullable<VariantProps<typeof attachmentVariants>['zSize']>;
export type ZardAttachmentOrientationVariants = NonNullable<VariantProps<typeof attachmentVariants>['zOrientation']>;
export type ZardAttachmentMediaVariantVariants = NonNullable<VariantProps<typeof attachmentMediaVariants>['zVariant']>;
